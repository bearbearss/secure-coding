# 보안 취약점 점검 및 개선 내역

개발 과정에서 OWASP Top 10 및 일반적인 웹 취약점 항목을 기준으로 자체 점검하며
발견 즉시 코드에 반영했다. 초기 설계 대비 "그대로 뒀다면 발생했을 문제"와
"실제로 적용한 개선"을 짝지어 정리한다.

## 1. 인증/인가 (Authentication & Authorization)

| # | 취약점 (방치 시) | 개선 내용 | 위치 |
|---|---|---|---|
| 1 | 비밀번호를 평문 또는 MD5/SHA1 등 취약한 해시로 저장 | `bcrypt` (salt 포함, cost factor 자동) 로 해싱 후 저장 | `routes/auth.py` |
| 2 | 짧고 단순한 비밀번호 허용 (사전 공격에 취약) | 최소 10자 + 영문/숫자/특수문자 조합 강제 (WTForms `Regexp`) | `forms.py` |
| 3 | 로그인 실패 시 "이메일 없음" / "비밀번호 틀림"을 다른 메시지로 노출 → User Enumeration | 이메일 존재 여부와 무관하게 항상 동일한 오류 메시지("이메일 또는 비밀번호가 올바르지 않습니다") | `routes/auth.py` |
| 4 | 로그인 폼에 무제한 요청 허용 → 무차별 대입(Brute-force) 공격 가능 | `Flask-Limiter`로 로그인 엔드포인트에 분당 5회 제한 | `routes/auth.py` |
| 5 | 로그인 후 `next` 파라미터를 검증 없이 리다이렉트 → Open Redirect (피싱에 악용) | `next`가 `/`로 시작하는 내부 경로일 때만 리다이렉트 허용 | `routes/auth.py` |
| 6 | 세션 쿠키 탈취/고정(Session Fixation) 위험 | `login_manager.session_protection='strong'`, `SESSION_COOKIE_HTTPONLY`, `SameSite=Lax`, 30분 세션 만료 | `app/__init__.py`, `config.py` |

## 2. 접근 제어 - IDOR (Insecure Direct Object Reference)

가장 신경 쓴 부분. 초기 설계에서는 URL의 리소스 ID(`item_id`, `order_id`, `order_detail_id`)만
믿고 조회/삭제하도록 짤 뻔했는데, 이 경우 로그인한 사용자가 **다른 사용자의 리소스 ID를
URL에 넣기만 해도** 접근이 가능해지는 전형적인 IDOR 취약점이 발생한다.

- 장바구니 삭제(`/cart/remove/<id>`): 아이템의 `user_id`가 `current_user.id`와 다르면 403
- 주문 상세 조회(`/orders/<id>`): 주문의 `user_id`가 다르면 403
- 리뷰 작성(`/reviews/create/<order_detail_id>`): 주문상세의 소유자가 아니면 403,
  본인 주문이라도 `status != 'PAID'`면 거부 (실구매 인증)

→ `tests/test_cart_order_security.py`, `tests/test_review_security.py`에서
   "타인 계정으로 로그인 후 다른 사용자의 리소스 ID로 접근 시도" 시나리오를 테스트로 고정해
   회귀(regression)를 방지했다.

## 3. 인젝션 (Injection)

- 모든 DB 접근을 SQLAlchemy ORM으로 처리해 쿼리 파라미터가 항상 바인딩됨 → SQL Injection 원천 차단.
  (raw SQL 문자열 조합을 전혀 사용하지 않음)
- `category_id` 등 URL 쿼리 파라미터는 `request.args.get(..., type=int)`로 강제 캐스팅해
  숫자가 아닌 값이 들어오면 애초에 None 처리되도록 함.

## 4. XSS (Cross-Site Scripting)

- Jinja2 템플릿의 autoescape가 기본 활성화되어 있어, 사용자가 입력한 리뷰 내용/이름 등이
  그대로 HTML로 출력되지 않고 이스케이프됨을 확인.
- `Flask-Talisman`으로 `Content-Security-Policy: default-src 'self'`를 적용해
  외부 스크립트 삽입이나 인라인 스크립트 실행 여지를 최소화.

## 5. CSRF (Cross-Site Request Forgery)

- 모든 상태 변경 요청(회원가입/로그인/장바구니/주문/리뷰)은 `Flask-WTF`의 CSRF 토큰을
  `form.hidden_tag()` 또는 `csrf_token()`으로 강제 포함하도록 구성.
- 토큰 없는 POST 요청은 자동으로 400 처리됨 (Flask-WTF 기본 동작).

## 6. 파일 업로드 (리뷰 사진)

초기에 "사용자가 업로드한 파일명을 그대로 저장"하는 방식으로 짤 뻔했는데, 이 경우:
- 확장자를 위장한 실행 파일(`shell.php.jpg` 등) 업로드
- 경로 조작(`../../app.py`) 시도
- 파일명 충돌로 인한 기존 파일 덮어쓰기

세 가지 문제가 모두 발생할 수 있어 아래와 같이 개선:
1. 확장자 화이트리스트(`png, jpg, jpeg, webp`)만 허용 (`FileAllowed`)
2. 파일 크기 2MB 제한 (`FileSize`) — 대용량 업로드를 통한 DoS 방지
3. 저장 시 원본 파일명을 버리고 `uuid4().hex + 확장자`로 완전히 새로 생성 → 경로 조작/충돌/실행파일 위장 무력화
4. 전역 `MAX_CONTENT_LENGTH`(5MB)로 요청 자체의 최대 크기도 제한

`tests/test_review_security.py::test_malicious_file_extension_rejected`에서
PHP 웹쉘 형태의 파일 업로드 시도가 차단되는지 확인.

## 7. 동시성 / 비즈니스 로직 결함 (Race Condition)

- 초기 설계대로 "재고 확인 → (사용자 간 텀 발생) → 재고 차감"을 그대로 뒀다면,
  두 사용자가 거의 동시에 마지막 재고 1개를 주문할 경우 **재고가 음수가 되는 race condition**이
  발생할 수 있다 (TOCTOU: Time-Of-Check to Time-Of-Use).
- `ProductOption` 조회 시 `with_for_update()`로 행 잠금을 걸어, 동일 옵션에 대한 동시 결제
  요청이 순차적으로 처리되도록 개선. 트랜잭션 실패 시 전체 롤백.

## 8. 민감정보/설정 관리

- `SECRET_KEY`, `DATABASE_URL` 등을 코드에 하드코딩하지 않고 `.env`로 분리,
  `.env`는 `.gitignore`에 포함해 저장소에 커밋되지 않도록 함.
- `SECRET_KEY` 미설정 시 앱이 기본값으로 조용히 뜨지 않고 명시적으로 기동 실패하도록 처리
  (하드코딩된 기본 시크릿이 운영에 그대로 노출되는 사고 방지).
- 결제번호를 순차 정수(예: `payments.id`)로 노출하면 다른 사용자의 결제 건수/순서를
  추측하거나 URL 조작으로 타 결제 정보 접근을 시도할 여지가 있어, 추측 불가능한 UUID로 생성.

## 9. 기타 설정

- `debug=True`로 개발 서버를 운영에 노출하면 Werkzeug 디버거를 통한 임의 코드 실행이
  가능해지는 심각한 취약점으로 이어질 수 있어, 기본값을 `False`로 고정하고
  `FLASK_DEBUG` 환경변수로만 명시적으로 켜지도록 제한.
- 응답에 `X-Content-Type-Options: nosniff`, `X-Frame-Options`(클릭재킹 방지) 등
  보안 헤더가 실제로 적용되는지 `curl -I`로 직접 확인함.

## 요약

| 카테고리 | 발견 시나리오 | 상태 |
|---|---|---|
| 인증 | 약한 비밀번호/평문 저장/무제한 로그인 시도 | 해결 |
| 인가(IDOR) | 타인의 장바구니/주문/리뷰 접근 | 해결 (테스트로 고정) |
| 인젝션 | SQL Injection | ORM 사용으로 원천 차단 |
| XSS | 리뷰/이름 등 사용자 입력 반사 | Jinja2 autoescape + CSP |
| CSRF | 상태변경 요청 위조 | Flask-WTF 토큰 |
| 파일 업로드 | 확장자 위장, 경로 조작 | 화이트리스트 + UUID 리네임 |
| 동시성 | 재고 race condition | 행 잠금(SELECT FOR UPDATE) |
| 설정 관리 | 시크릿 하드코딩, debug 모드 노출 | .env 분리 + 강제 검증 |

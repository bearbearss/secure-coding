# Tiny Second-hand Shopping Platform 개발 보고서

## 1. 요구사항 분석

과제에서 주어진 최소 요구사항을 4개 도메인으로 분해했다.

### 1.1 회원 관리
- 이메일을 식별자로 하는 가입 (비밀번호/이름/전화번호/배송지 주소 포함)
- 구매 금액 기반 등급(일반/실버/골드) 부여, 등급별 할인율 → **등급:회원 = 1:N**
- 장바구니: 상품/옵션/수량/담은 일시 저장

### 1.2 상품 및 재고 관리
- 카테고리 대분류-소분류 계층 구조 (자기참조 관계)
- 상품: 상품코드(unique) / 상품명 / 기본가격 / 제조사 / 설명
- 옵션: 사이즈 × 색상의 다치 종속성 → 별도 엔티티로 분리해 정규화
- 재고: `[상품코드-사이즈-색상]` 조합별 독립 수량 → 옵션 테이블에 `(product_id, size, color)`
  복합 유니크 제약 + surrogate key로 설계 (요구사항에서 "복합키 또는 대리키 모두 허용"이라 명시되어 있어 대리키 방식 채택, FK 참조 단순화 목적)

### 1.3 주문 및 결제 관리
- 회원:주문 = 1:N
- 주문:상품 = M:N → **주문상세(OrderDetail)** 엔티티로 관계 해소, 주문 당시 가격을 스냅샷으로 저장
- 주문:결제 = 1:1
- 배송지: 회원 주소와 별도로 주문별 스냅샷 저장 (이력 유지 목적)

### 1.4 리뷰 및 평점
- 리뷰 작성 권한은 반드시 "구매 이력"(OrderDetail)에 연결되어야 함 → 실구매 인증
- 별점(1~5) + 텍스트 + 착용 사진, 상품 페이지에서 평균 평점 집계 표시

## 2. 시스템 설계

### 2.1 ERD 요약 (엔티티 관계)

```
MembershipGrade 1 ──< N User
User 1 ──< N CartItem >── N ProductOption
User 1 ──< N Order
Category 1 ──< N Category (자기참조, 대분류-소분류)
Category 1 ──< N Product
Product 1 ──< N ProductOption (사이즈×색상, 재고 보유)
Order 1 ──< N OrderDetail >── N ProductOption   (M:N 해소 엔티티)
Order 1 ──1 Payment
Order 1 ──1 ShippingAddress
OrderDetail 1 ──1 Review (구매 건당 리뷰 1개, 실구매 인증)
User 1 ──< N Review
```

### 2.2 기술 스택 선정 이유
- **Flask + SQLAlchemy**: 요구사항이 관계형 스키마(1:N, M:N 해소, 복합키) 설계 자체가
  핵심이라 ORM 기반 관계형 DB가 자연스러움. SQLite로 시작해 운영 시 `DATABASE_URL`
  환경변수만 바꾸면 PostgreSQL 등으로 즉시 전환 가능하도록 설계.
- **Flask-Login / Flask-WTF / Flask-Limiter / Flask-Talisman**: 인증, CSRF, rate limit,
  보안 헤더를 매번 직접 구현하지 않고 검증된 라이브러리로 커버해 실수를 줄임.
- **bcrypt**: 비밀번호 저장에 특화된 느린 해시 함수 (레인보우 테이블/무차별 대입 대응).

### 2.3 계층 구조
```
app/
├── models/models.py   # 데이터 계층 (ERD)
├── forms.py           # 입력 검증 계층 (WTForms)
├── routes/            # 컨트롤러 계층 (Blueprint 단위 분리)
└── templates/         # 뷰 계층 (Jinja2, autoescape)
```
관심사를 분리해 각 계층이 독립적으로 테스트/교체 가능하도록 구성했다.

## 3. 구현

### 3.1 핵심 비즈니스 로직
- **회원 등급 자동 승급**: 결제 완료 시 `total_purchase_amount` 누적, 임계값(30만/100만원)
  기준으로 등급 재계산 (`order.py::_update_membership_grade`).
- **주문 시 가격 스냅샷**: 상품 기본가에 등급 할인율을 적용한 가격을 `OrderDetail.price_at_order`에
  저장해, 이후 상품가/할인율이 바뀌어도 과거 주문 금액은 변하지 않도록 함.
- **재고 동시성 제어**: 결제 트랜잭션 내에서 `ProductOption`을 `with_for_update()`로 잠그고
  재고를 검증 후 차감, 실패 시 전체 롤백.

### 3.2 구현하며 겪은 주요 이슈
- Flask-SQLAlchemy가 `sqlite:///상대경로` 형태의 DB URI를 실행 위치에 따라 다르게 해석하는
  문제를 발견 → `config.py`에서 항상 프로젝트 루트 기준 절대경로로 변환하도록 수정.
- Flask-Talisman의 기본 `force_https=True`가 로컬 개발환경(HTTP)에서 리다이렉트 루프를
  일으킬 수 있어, 개발 환경에서는 `force_https=False`로 두고 운영 환경에서만 HTTPS를
  강제하도록 분리.

## 4. 체크리스트 및 테스팅

### 4.1 기능 체크리스트

| 항목 | 상태 |
|---|---|
| 이메일 기반 회원가입/로그인 | ✅ |
| 등급별 할인율 적용 | ✅ |
| 장바구니 담기/삭제 | ✅ |
| 대/소분류 카테고리 조회 | ✅ |
| 옵션(사이즈×색상)별 독립 재고 | ✅ |
| 주문/결제/배송지 스냅샷 저장 | ✅ |
| 실구매 인증 리뷰 + 평균 평점 | ✅ |

### 4.2 보안 테스트 (pytest, 16개 전부 통과)

- `tests/test_auth_security.py` (7개): 약한 비밀번호 차단, 이메일 중복 차단, 로그인 실패
  메시지 일관성(user enumeration 방지), bcrypt 해시 저장 확인, 로그인 rate limit(429) 확인 등
- `tests/test_cart_order_security.py` (5개): 재고 정상 차감, 재고 초과 주문 방지, 장바구니/주문
  IDOR 차단(403), 비로그인 접근 차단(302 리다이렉트)
- `tests/test_review_security.py` (4개): 미구매 리뷰 차단, 타인 구매건 리뷰 차단, 악성 확장자
  업로드 차단, 중복 리뷰 차단

```bash
$ pytest tests/ -v
================= 16 passed, 72 warnings in 8.64s =================
```

수동 검증도 병행: `curl`로 서버를 직접 띄워 주요 페이지(홈/상품목록/상품상세/회원가입/로그인)의
HTTP 200 응답과, 응답 헤더에 `Content-Security-Policy`, `X-Frame-Options`,
`X-Content-Type-Options`가 실제로 포함되는지 확인했다.

### 4.3 발견한 보안 약점과 개선
별도 문서 [`security.md`](./security.md)에 OWASP 관점으로 정리 (인증/IDOR/인젝션/XSS/CSRF/
파일업로드/동시성/설정관리 8개 카테고리).

## 5. 유지보수 계획

- **DB 마이그레이션**: 현재는 `db.create_all()` 기반이라 스키마 변경 시 데이터 유실 위험이
  있음. 실제 운영 전환 시 `Flask-Migrate`(Alembic) 도입 필요.
- **관리자 기능**: 현재 상품 등록/카테고리 관리는 `seed.py` 스크립트로만 가능. 향후 `role`
  컬럼을 `User`에 추가해 관리자 전용 라우트(상품 CRUD, 주문 상태 변경)를 별도 권한 체계로 분리 예정.
- **결제 연동**: 현재 `Payment`는 결제 수단/금액을 기록만 하는 모의 구현. 실제 PG사(간편결제,
  카드사) 연동 시 웹훅 서명 검증 등 추가 보안 검토 필요.
- **로그/모니터링**: rate limit 저장소가 현재 in-memory라 다중 서버 환경에서는 Redis 등
  외부 저장소로 교체 필요 (`Flask-Limiter` 경고에 명시됨).
- **의존성 관리**: `requirements.txt`의 라이브러리 버전을 주기적으로 점검해 알려진 CVE에
  대응 (예: `pip-audit` 등 도구 활용 검토).

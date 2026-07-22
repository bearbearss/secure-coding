# Tiny Second-hand Shopping Platform

중고 의류 거래를 위한 미니 이커머스 플랫폼. 회원/등급 관리, 상품·옵션·재고 관리,
장바구니, 주문/결제, 실구매자 리뷰 기능을 제공합니다.

## 기술 스택
- Backend: Python 3.12, Flask 3.x, Flask-SQLAlchemy, Flask-Login, Flask-WTF
- DB: SQLite (개발) / PostgreSQL 등으로 교체 가능
- 보안: bcrypt(비밀번호 해싱), Flask-WTF(CSRF), Flask-Limiter(rate limit), Flask-Talisman(보안 헤더)
- Test: pytest

## 프로젝트 구조
```
secondhand-shop/
├── app/
│   ├── models/models.py     # ERD (회원/등급/카테고리/상품/옵션/주문/결제/배송지/리뷰)
│   ├── routes/              # auth, product, cart, order, review, main
│   ├── forms.py             # WTForms 서버사이드 입력 검증
│   ├── templates/
│   └── static/
├── tests/                   # pytest 보안/기능 테스트
├── docs/
│   ├── report.md            # 개발 전 과정 보고서
│   └── security.md          # 보안 약점 및 개선 내역
├── config.py
├── run.py                   # 앱 실행 엔트리포인트
├── seed.py                  # 초기 데이터(등급/카테고리/샘플 상품) 생성
├── requirements.txt
├── .env.example
└── .gitignore
```

## 환경 설정 및 실행 방법

### 1. 저장소 클론
```bash
git clone <this-repo-url>
cd secondhand-shop
```

### 2. 가상환경 생성 및 패키지 설치
```bash
python3 -m venv venv
source venv/bin/activate        # Windows: venv\Scripts\activate
pip install -r requirements.txt
```

### 3. 환경변수 설정
```bash
cp .env.example .env
python3 -c "import secrets; print(secrets.token_hex(32))"   # 출력값을 복사
# .env 파일을 열어 SECRET_KEY=<복사한 값> 으로 채워넣기
```
> `.env`는 `.gitignore`에 포함되어 있어 절대 커밋되지 않습니다. `SECRET_KEY`를 채우지 않으면
> 앱이 의도적으로 기동되지 않습니다 (하드코딩된 기본 시크릿 사용 방지).

### 4. DB 초기화 및 샘플 데이터 생성
```bash
mkdir -p instance
python seed.py
```

### 5. 서버 실행
```bash
python run.py
```
브라우저에서 http://127.0.0.1:5000 접속.

개발 중 디버그 모드가 필요하면:
```bash
FLASK_DEBUG=1 python run.py
```
> 운영 배포 시에는 반드시 `FLASK_DEBUG` 미설정(기본 off) + gunicorn 등 프로덕션 WSGI 서버 사용.

### 6. 테스트 실행
```bash
pytest tests/ -v
```

## 주요 기능
- 회원가입/로그인 (이메일 식별자, bcrypt 해싱, 등급 자동 승급: 일반→실버(30만원)→골드(100만원))
- 카테고리(대/소분류)별 상품 목록, 사이즈/색상 옵션별 독립 재고
- 장바구니 담기/삭제
- 주문/결제 (배송지 스냅샷 저장, 결제정보 1:1, 재고 동시성 안전 차감)
- 실구매 인증 리뷰 (별점 + 텍스트 + 사진, 평균 평점 표시)

## 보안 관련
개발 과정에서 발견한 보안 약점과 개선 내역은 [`docs/security.md`](docs/security.md) 참고.
전체 개발 과정(요구사항 분석~유지보수)은 [`docs/report.md`](docs/report.md) 참고.

# Tiny Second-hand Shopping Platform

중고 의류 쇼핑 플랫폼. 시큐어코딩 과제 제출용으로, 요구사항 분석부터 구현·테스트·보안점검까지 전 과정을 다룹니다.

- 상세 보고서: [docs/REPORT.md](docs/REPORT.md)
- 보안 약점 점검/개선 내역: [docs/SECURITY.md](docs/SECURITY.md)
- 테스트 체크리스트: [docs/CHECKLIST.md](docs/CHECKLIST.md)

## 기술 스택

- **Backend**: Java 21, Spring Boot 3.5 (Web / Data JPA / Security / Validation), MySQL 8, Flyway, JWT(jjwt), Maven
- **Frontend**: React 19 + TypeScript, Vite, React Router, Axios
- **Test**: JUnit5 + Spring Boot Test(MockMvc), H2(테스트용)

## 디렉터리 구조

```
backend/    Spring Boot API 서버
frontend/   React SPA
docs/       보고서 / 보안점검 / 체크리스트
```

## 환경 설정 및 실행 방법

### 0. 사전 요구사항

- Java 21 이상 (JDK)
- Node.js 20 이상, npm
- MySQL 8.x (로컬 설치 또는 Docker)

### 1. 데이터베이스 준비

MySQL에 접속해 애플리케이션 전용 데이터베이스/계정을 만듭니다.

```sql
CREATE DATABASE tiny_secondhand CHARACTER SET utf8mb4;
CREATE USER 'tiny_app'@'%' IDENTIFIED BY '원하는_비밀번호';
GRANT ALL PRIVILEGES ON tiny_secondhand.* TO 'tiny_app'@'%';
FLUSH PRIVILEGES;
```

또는 저장소 루트의 `docker-compose.yml`로 MySQL 컨테이너를 띄울 수 있습니다.

```bash
docker compose up -d
```

### 2. 백엔드 실행

```bash
cd backend
cp .env.example .env   # 아래 환경변수를 채운 뒤 값을 셸에 export 하거나 IDE 실행설정에 등록
```

필수 환경변수:

| 변수 | 설명 | 예시 |
|---|---|---|
| `DB_HOST` / `DB_PORT` / `DB_NAME` | MySQL 접속 정보 | `localhost` / `3306` / `tiny_secondhand` |
| `DB_USERNAME` / `DB_PASSWORD` | DB 계정 | `tiny_app` / `...` |
| `JWT_SECRET` | JWT 서명키. **32바이트 이상**, 값이 없거나 짧으면 기동이 거부됩니다 | `openssl rand -base64 48` 로 생성 |
| `CORS_ALLOWED_ORIGINS` | 프론트엔드 오리진 (콤마로 다중 지정 가능) | `http://localhost:5173` |
| `ADMIN_BOOTSTRAP_EMAIL` / `ADMIN_BOOTSTRAP_PASSWORD` | (최초 1회, 선택) 관리자 계정 자동 생성 | - |

```bash
./mvnw spring-boot:run
```

기본 포트는 `8080`이며 `SERVER_PORT` 환경변수로 변경할 수 있습니다.

- API 문서(Swagger UI): http://localhost:8080/swagger-ui.html
- 헬스체크: http://localhost:8080/actuator/health

### 3. 프론트엔드 실행

```bash
cd frontend
cp .env.example .env   # VITE_API_BASE_URL이 백엔드 주소를 가리키는지 확인
npm install
npm run dev
```

http://localhost:5173 에서 접속합니다.

### 4. 테스트 실행

```bash
cd backend
./mvnw test
```

H2 인메모리 DB로 통합테스트(회원가입~주문~리뷰 골든패스, 계정잠금, IDOR/권한 체크 등)를 수행합니다. 상세 내역은 [docs/CHECKLIST.md](docs/CHECKLIST.md) 참고.

### 5. 관리자 계정

기본 시드 데이터에는 관리자 계정이 포함되어 있지 않습니다(하드코딩된 자격증명을 두지 않기 위함). 백엔드를 **최초 실행**할 때 `ADMIN_BOOTSTRAP_EMAIL`, `ADMIN_BOOTSTRAP_PASSWORD` 환경변수를 지정하면 해당 계정이 관리자 권한으로 자동 생성됩니다. 관리자로 로그인하면 상단 메뉴의 "상품관리"에서 카테고리/상품 등록, 재고 수정이 가능합니다.

## 주요 기능

- 회원가입/로그인(JWT), 등급(일반/실버/골드) 자동 산정, 마이페이지(정보수정/비밀번호변경)
- 카테고리(대/소분류)·상품·사이즈/색상 옵션별 재고 관리(관리자)
- 장바구니, 주문/결제(모의 결제), 배송지 별도 저장
- 실구매자 검증 기반 리뷰(별점/텍스트/사진)

## 라이선스

과제 제출용 프로젝트입니다.

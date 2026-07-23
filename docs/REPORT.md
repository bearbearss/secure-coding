# Tiny Second-hand Shopping Platform — 개발 보고서

## 1. 요구사항 분석

### 1.1 기능 요구사항

**회원 관리**
- 이메일을 식별자(PK)로 회원가입, 비밀번호/이름/전화번호/배송지 입력
- 구매 누적금액에 따른 자동 등급 부여(일반/실버/골드)와 등급별 할인율 적용
- 장바구니: 상품 옵션·수량·담은 일시 저장

**상품 및 재고 관리**
- 카테고리 대분류-소분류 계층 구조
- 상품코드(고유), 상품명, 기본가격, 제조사, 설명
- 사이즈(S/M/L) × 색상(다수) 조합의 옵션별 독립 재고

**주문 및 결제 관리**
- 회원 1건이 여러 상품(옵션 포함)을 한 번에 주문
- 주문상세에 주문 당시 가격 기록(M:N 관계 해소)
- 결제(주문과 1:1): 결제번호/수단/금액/일시
- 배송지는 회원 주소와 별도로 주문마다 저장(이력 보존)

**리뷰**
- 실구매자만 작성 가능(주문상세와 연결)
- 별점(1~5)/텍스트/착용사진, 상품별 평균 평점·목록 조회

### 1.2 비기능 요구사항 (보안)

과목 특성상 "보안 약점이 없도록" 이라는 요구가 명시적 요구사항의 일부라고 판단해, 인증/인가, 입력검증, 파일업로드, 동시성, 에러처리 등을 설계 단계부터 KISA 소프트웨어 보안약점 진단기준 7개 분류를 기준으로 반영했다. 상세는 [SECURITY.md](SECURITY.md) 참고.

## 2. 시스템 설계

### 2.1 ERD

```
Grade (1) ── (N) Member (1) ── (N) CartItem (N) ── (1) ProductOption (N) ── (1) Product (N) ── (1) Category(자기참조: 대/소분류)
Member (1) ── (N) Order (1) ── (N) OrderItem (N) ── (1) ProductOption
Order  (1) ── (1) Payment
Order  (1) ── (1) ShippingInfo
OrderItem (1) ── (1) Review (N) ── (1) Member / ProductOption
```

- **다치종속성 해소**: 상품의 사이즈×색상 조합을 `ProductOption`이라는 별도 엔티티(대리키 `id`)로 분리하고, `UNIQUE(product_id, size, color)` 제약으로 동일 조합 중복을 방지. 재고(`stock_quantity`)도 이 옵션 단위로 관리해 "[상품코드-사이즈-색상]별 독립 재고" 요구를 만족.
- **M:N 해소**: 주문과 상품(옵션) 사이에 `OrderItem`을 두어 주문수량과 주문 당시 가격(`price_at_order`)을 기록.
- **이력 보존**: `ShippingInfo`를 `Member`의 주소가 아니라 `Order`에 1:1로 연결해, 이후 회원이 주소를 바꿔도 과거 주문의 배송지 기록은 그대로 남는다.
- 전체 DDL: `backend/src/main/resources/db/migration/V1__init_schema.sql`

### 2.2 API 설계

REST, JSON(리뷰 사진 업로드만 `multipart/form-data`). 인증은 `Authorization: Bearer <JWT>`.

| 영역 | 대표 엔드포인트 |
|---|---|
| 인증 | `POST /api/auth/signup`, `POST /api/auth/login` |
| 내정보 | `GET/PUT /api/members/me`, `PATCH /api/members/me/password` |
| 카테고리 | `GET /api/categories`, `POST /api/admin/categories` |
| 상품 | `GET /api/products`, `GET /api/products/{id}`, `POST/PUT /api/admin/products/**` |
| 장바구니 | `GET/POST /api/cart`, `PUT/DELETE /api/cart/{id}` |
| 주문 | `POST /api/orders`, `GET /api/orders`, `GET /api/orders/{id}` |
| 리뷰 | `GET /api/products/{id}/reviews`, `POST /api/reviews` |

전체 스펙은 백엔드 기동 후 Swagger UI(`/swagger-ui.html`)에서 확인 가능.

### 2.3 아키텍처

```
[React SPA (Vite)] --Axios(JWT Bearer)--> [Spring Boot REST API] --JPA--> [MySQL]
                                             │
                                             └─ Flyway(스키마 버전관리), 업로드 파일은 로컬 디스크(/uploads)
```

패키지는 계층형이 아니라 도메인(모듈) 기준으로 구성했다: `member`, `grade`, `category`, `product`, `cart`, `order`, `payment`, `review`, 그리고 인증/예외/설정을 모은 `common`.

## 3. 구현

### 3.1 기술 스택 선정 이유

- **Spring Boot 3.5 / Java 21**: 강타입·성숙한 생태계로 검증/인가/트랜잭션 처리를 선언적으로 다룰 수 있어 보안 요구사항 구현에 유리.
- **Flyway**: `ddl-auto=update` 대신 명시적 마이그레이션을 사용해 스키마 변경 이력을 코드로 추적하고, 운영 DB에서도 예측 가능한 스키마 적용을 보장.
- **JWT(세션리스)**: 별도 서버 세션 저장소 없이 수평 확장이 쉽고, 쿠키를 쓰지 않아 CSRF 공격 벡터 자체가 사라진다는 보안상 이점이 있어 채택.
- **React + TypeScript + Vite**: 타입 안정성과 빠른 개발 피드백.

### 3.2 핵심 구현 포인트

- **등급 자동 산정**: 결제 완료 시 `Member.totalPurchaseAmount`를 누적하고, `GradeService.resolveGradeFor()`가 누적금액 기준 최고 등급을 찾아 갱신(`OrderService.createOrder`).
- **동시 주문 재고 처리**: 체크아웃 시 관련된 모든 `ProductOption`을 id 오름차순으로 비관적 락(`SELECT ... FOR UPDATE`)으로 잠근 뒤 재고를 검증·차감해, 동시 주문에도 재고가 음수가 되지 않고 데드락도 방지.
- **실구매 검증 리뷰**: 리뷰는 `orderItemId`로 "해당 주문상세가 로그인한 회원의 것인지"를 리포지토리 조건(`findByIdAndOrderMemberEmail`)에서 바로 검증 — 소유권 검증과 실구매 검증을 하나의 쿼리로 처리.
- **DTO 경계**: 모든 컨트롤러는 엔티티를 직접 노출/바인딩하지 않고 요청·응답 DTO(record)를 사용.

## 4. 테스트

### 4.1 자동화 테스트

`backend/src/test` — JUnit5 + Spring Boot Test(MockMvc) + H2. 실행: `./mvnw test`.

- `AuthFlowIntegrationTest`: 회원가입/로그인/중복이메일/약한비밀번호 거부/로그인 실패 5회 후 계정잠금/인증 필요 엔드포인트 보호 — 6개 케이스
- `GoldenPathIntegrationTest`: 관리자 카테고리·상품 등록 → 비로그인 조회 가능 → 일반회원의 관리자 API 접근 거부 → 장바구니 → 주문/결제 → 재고 차감 확인 → 등급 자동 갱신 확인 → 타인 주문 조회 차단(IDOR) → 미구매 리뷰 작성 차단 → 리뷰 작성/중복 리뷰 거부, 재고 부족 시 장바구니 담기 거부 — 2개 시나리오(다수 검증 포함)

총 8개 테스트, 전부 통과.

### 4.2 수동/브라우저 검증

Playwright로 실제 브라우저(Chromium)를 구동해 프론트엔드↔백엔드 통합 골든패스를 검증: 회원가입 → 로그인 → 관리자 상품 등록 → 상품 조회 → 장바구니 담기 → 주문/결제 → 주문상세 조회 → 리뷰 작성 → 마이페이지에서 등급 반영 확인. 콘솔 에러 없음을 확인했고, 이 과정에서 결제 후 화면 등급 미갱신 버그를 발견해 수정했다(SECURITY.md 3장 참고).

### 4.3 체크리스트

기능·보안 테스트 항목과 결과는 [CHECKLIST.md](CHECKLIST.md)에 정리했다.

## 5. 보안 약점 점검

설계 시 반영한 대책과, 실제 발견하여 수정한 약점(로그인 잠금이 트랜잭션 롤백으로 무력화되던 문제 등)은 [SECURITY.md](SECURITY.md)에 별도로 정리했다.

## 6. 유지보수

- **스키마 변경**: 항상 새 Flyway 마이그레이션 파일(`V{n}__description.sql`)을 추가한다. 기존 파일은 수정하지 않는다(체크섬 불일치로 배포 환경에서 실패한다).
- **환경변수**: 자격증명/시크릿은 코드에 두지 않고 환경변수로만 주입한다(`.env.example` 참고).
- **로깅/모니터링**: 현재는 콘솔 로그와 `/actuator/health`만 제공한다. 운영 전환 시 구조화 로깅(JSON) + 중앙 로그 수집, 실패 로그인/결제 실패에 대한 알림을 추가하는 것을 권장한다.
- **알려진 한계와 개선 과제**: [SECURITY.md](SECURITY.md) 3장(JWT 폐기 불가, IP 레이트리밋 부재, Swagger 기본 공개 등) 참고.

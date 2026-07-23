# 보안 약점 점검 및 개선 내역

행정안전부/KISA 소프트웨어 보안약점 진단기준의 7개 대분류를 기준으로 설계·구현 시 반영한 대응과, 개발·테스트 과정에서 실제로 발견하여 수정한 약점을 정리한다.

## 1. 설계 단계부터 반영한 보안 대책 (카테고리별)

### 1) 입력데이터 검증 및 표현

| 위협 | 대응 |
|---|---|
| SQL Injection | 모든 DB 접근을 Spring Data JPA / JPQL 파라미터 바인딩으로 처리. 문자열 결합으로 쿼리를 생성하는 코드 없음 (`ProductRepository`, `ReviewRepository` 등 전 리포지토리 확인). |
| XSS | React가 렌더링 시 자동으로 이스케이프(`{}` 바인딩만 사용, `dangerouslySetInnerHTML` 미사용 — 코드 전체 grep으로 확인). 리뷰 텍스트/상품 설명 등 사용자 입력은 모두 JSX 텍스트 노드로만 출력. |
| 파일 업로드 위장 | 리뷰 사진 업로드 시 (1) Content-Type 화이트리스트, (2) 실제 파일의 매직바이트 검사, (3) 저장 파일명은 원본명과 무관한 UUID로 생성, (4) 경로 정규화 후 대상 디렉터리 하위인지 검증(Path Traversal 차단). `FileStorageService` 참고. |
| 입력값 형식 검증 | 이메일/전화번호/비밀번호 정책 등을 Bean Validation(`@Valid`, `@Pattern`, `@Size`)으로 컨트롤러 진입 시점에 강제. |

### 2) 보안기능

| 위협 | 대응 |
|---|---|
| 취약한 비밀번호 저장 | BCrypt 해싱(`BCryptPasswordEncoder`), 평문 저장/로깅 없음. |
| 취약한 비밀번호 정책 | 가입/비밀번호 변경 시 영문+숫자 8자 이상 강제. |
| 무차별대입공격 | 로그인 5회 실패 시 계정 15분 잠금(`Member.registerLoginFailure`). |
| 인가 우회 | `/api/admin/**`는 `ROLE_ADMIN`만 접근 가능하도록 `SecurityConfig`에서 강제. 상품/카테고리 등록·재고수정 API가 모두 이 경로 하위에 있는지 확인. |
| IDOR(권한 없는 자원 접근) | 장바구니·주문·리뷰 등 모든 "내 것" 조회/수정은 URL 파라미터가 아니라 JWT에서 추출한 이메일로 소유권을 재검증(`CartService.getOwnedItem`, `OrderRepository.findByIdAndMemberEmail`, `OrderItemRepository.findByIdAndOrderMemberEmail`). 통합테스트로 타인 주문 조회(404), 미구매 리뷰 작성(403) 차단을 검증함. |
| 하드코딩된 자격증명 | DB 계정, JWT 시크릿을 코드에 두지 않고 전부 환경변수로 주입. 관리자 계정도 시드 데이터로 심지 않고, `ADMIN_BOOTSTRAP_EMAIL/PASSWORD` 환경변수가 설정된 경우에만 최초 1회 생성(`AdminBootstrapRunner`). JWT 시크릿이 없거나 32바이트 미만이면 기동 자체를 실패시킴(`JwtTokenProvider.init`). |
| 세션 하이재킹 / XSS로 인한 토큰 탈취 | 프론트엔드는 JWT를 `localStorage`가 아닌 `sessionStorage`에 보관(탭 종료 시 소멸) + 만료시간을 1시간으로 짧게 설정해 노출 시간을 최소화. 완전한 대안(httpOnly 쿠키)은 별도 CSRF 대응이 필요해 이번 범위에서는 트레이드오프로 남겨둠. |
| CSRF | 인증을 쿠키가 아닌 Authorization 헤더의 Bearer 토큰으로만 수행(세션리스, `SessionCreationPolicy.STATELESS`) → 브라우저가 자동으로 첨부하는 자격증명이 없으므로 CSRF 공격 벡터 자체가 성립하지 않음. CSRF 필터는 명시적으로 비활성화하고 그 이유를 코드 주석으로 남김. |

### 3) 시간 및 상태

| 위협 | 대응 |
|---|---|
| 동시 주문으로 인한 재고 경쟁상태(race condition) | 주문 생성 시 관련된 모든 `ProductOption`을 **옵션 id 오름차순으로 정렬해** 비관적 락(`SELECT ... FOR UPDATE`, `findByIdForUpdate`)으로 잠근 뒤 재고를 차감 → 동시에 여러 주문이 들어와도 재고가 음수가 되지 않고, 잠그는 순서를 고정해 데드락도 방지. 관리자 재고 수정 경로는 `@Version` 낙관적 락으로 별도 보호. |

### 4) 에러처리

| 위협 | 대응 |
|---|---|
| 스택트레이스/내부 구조 노출 | `GlobalExceptionHandler`(`@RestControllerAdvice`)에서 모든 예외를 잡아 일관된 JSON(`ErrorResponse`)으로만 응답. `server.error.include-*`를 전부 `never`/`false`로 설정해 Spring 기본 에러 페이지도 상세정보를 반환하지 않도록 함. 예외 원문은 서버 로그에만 남김. |
| 사용자 열거(enumeration) | 로그인 실패 시 "이메일 또는 비밀번호가 올바르지 않습니다"라는 동일 메시지만 반환(계정 존재 여부를 구분해서 알려주지 않음). |

### 5) 코드 오류

- 엔티티의 `equals/hashCode`는 식별자 기준으로만 구현(Lombok의 필드 전체 비교 대신 직접 재정의)해 JPA 프록시/컬렉션 사용 시 발생하는 흔한 버그를 예방.
- 트랜잭션 경계를 서비스 계층에 명확히 선언(`@Transactional`)하고, 읽기 전용 메서드는 `readOnly = true`로 구분.

### 6) 캡슐화

- 컨트롤러는 JPA 엔티티를 직접 요청/응답으로 노출하지 않고 전부 DTO(record)로 변환(`MemberResponse`, `ProductDetailResponse` 등) → 클라이언트가 의도하지 않은 필드(예: `role`, `totalPurchaseAmount`)를 요청 바디에 실어 보내 서버 상태를 조작하는 **Mass Assignment**를 원천 차단.
- 엔티티의 세터를 공개하지 않고, 의미 있는 도메인 메서드(`decreaseStock`, `registerLoginFailure`, `markPaid` 등)로만 상태를 변경.

### 7) API 오용

- CORS는 와일드카드(`*`)가 아니라 명시적 오리진 화이트리스트만 허용(`app.cors.allowed-origins`), `allowCredentials=false`(쿠키를 쓰지 않으므로).
- 보안 헤더: `X-Content-Type-Options`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`, HSTS(운영 HTTPS 환경 기준)를 Spring Security 기본 설정으로 적용.

## 2. 개발/테스트 과정에서 실제로 발견하여 수정한 약점

통합테스트를 작성해 실행하는 과정에서 아래 문제를 실제로 재현·확인했고, 코드를 수정해 해결했다. (설계 문서만으로는 드러나지 않고, 실행 결과로 확인된 것들이다.)

### (1) 로그인 실패 카운터가 트랜잭션 롤백으로 사라져 계정 잠금이 동작하지 않던 문제 — **보안기능 결함**

- **증상**: 통합테스트(`account_is_locked_after_repeated_login_failures`)에서 5회 연속 로그인 실패 후에도 이후 정상 로그인이 잠금 없이 성공함.
- **원인**: `AuthService.login()`이 클래스 레벨 `@Transactional`로 감싸져 있는 상태에서, 비밀번호 불일치 시 `member.registerLoginFailure()`로 실패 횟수를 올리고 저장한 뒤 `UnauthorizedException`(RuntimeException)을 던졌다. Spring의 선언적 트랜잭션은 **런타임 예외가 메서드 밖으로 전파되면 트랜잭션 전체를 롤백**하므로, 방금 저장한 실패 횟수 증가분까지 함께 롤백되어 DB에 반영되지 않았다. 즉 무차별대입공격 방어 기능이 실질적으로 전혀 동작하지 않고 있었다.
- **수정**: `login()` 메서드에 `@Transactional(noRollbackFor = BusinessException.class)`를 지정해, 인증 실패를 알리는 예외가 발생하더라도 실패 횟수/잠금 상태 갱신은 커밋되도록 변경. (`AuthService.java`)
- **검증**: 동일 통합테스트가 통과함을 확인(5회 실패 후 6번째 시도는 올바른 비밀번호로도 HTTP 423 반환).

### (2) Flyway 시드 데이터의 하드코딩 PK가 이후 생성되는 행과 충돌 — **데이터 무결성/가용성 문제**

- **증상**: 관리자 API로 카테고리를 생성하면 `PRIMARY KEY violation`으로 500 에러 발생.
- **원인**: 초기 시드 마이그레이션(V2)에서 카테고리에 `id`를 직접 지정해 삽입했는데, 일부 DB(H2 등)는 명시적으로 지정된 PK 값만큼 AUTO_INCREMENT 카운터를 자동으로 끌어올리지 않는다. 이후 애플리케이션이 생성하는 행이 시드 데이터와 동일한 id를 다시 사용하려 시도해 충돌했다.
- **수정**: 시드 데이터에서 명시적 id 지정을 제거하고, 자식 카테고리는 부모 이름으로 조회한 id를 서브쿼리로 참조하도록 변경(`V2__seed_reference_data.sql`). 이 문제를 계기로 V1 마이그레이션의 MySQL 전용 `ENGINE=InnoDB DEFAULT CHARSET=utf8mb4` 구문도 제거해, 동일한 마이그레이션 스크립트가 운영 MySQL과 테스트 H2 양쪽에서 동일하게 검증되도록 이식성을 높였다.
- **분류에 대한 참고**: 엄밀히는 KISA 7대 분류상 보안약점이라기보다 무결성/가용성 결함에 가깝지만, "테스트로 실제 동작을 검증하지 않으면 발견되지 않는 결함"이라는 점에서 (1)과 같은 맥락으로 기록한다.

### (3) 프론트엔드: 결제 완료 후 회원 등급 표시가 갱신되지 않던 문제 — **정보 최신성 문제**

- **증상**: 브라우저로 골든패스를 수동 검증하는 과정에서, 결제가 완료되어 서버에서는 등급이 "실버"로 올라갔는데도 화면 상단 네비게이션에는 계속 "일반"으로 표시됨.
- **원인**: 결제 성공 후 클라이언트의 인증 컨텍스트(`AuthContext`)가 갱신되지 않아 로그인 시점의 캐시된 회원 정보를 계속 보여주고 있었음.
- **수정**: 주문 생성 성공 시 `AuthContext.refresh()`를 호출해 최신 회원 정보(등급/누적구매액)를 다시 조회하도록 변경(`CheckoutPage.tsx`).
- **검증**: Playwright로 재현한 시나리오에서 주문 완료 직후 마이페이지에 "실버 (할인율 3%)"가 정상 표시됨을 스크린샷으로 확인.

## 3. 알려진 한계 / 향후 개선 과제 (유지보수 관점)

- **JWT 폐기(revocation) 불가**: 로그아웃/비밀번호 변경 시 이미 발급된 토큰을 서버에서 무효화할 수 없음(만료 전까지 유효). 만료시간을 1시간으로 짧게 유지해 위험을 완화 중이며, 운영 전환 시 Redis 기반 토큰 블랙리스트 또는 짧은 액세스 토큰 + 리프레시 토큰 조합 도입을 권장.
- **IP 기반 Rate Limit 부재**: 계정 단위 잠금은 있으나, 회원가입/로그인 엔드포인트에 대한 IP 단위 요청 제한(예: bucket4j, WAF)은 미적용. 대규모 트래픽 환경에서는 추가 필요.
- **Swagger UI가 기본 공개**: 개발 편의를 위해 `/swagger-ui/**`를 인증 없이 열어두었음. 운영 배포 시에는 비활성화하거나 관리자 인증 뒤로 옮기는 것을 권장.
- **HTTPS는 배포 환경 책임**: 애플리케이션 레벨에서 HSTS 헤더는 추가했지만 TLS 종단 자체는 리버스 프록시/로드밸런서에서 처리해야 함. 로컬 개발은 HTTP로 동작.
- **의존성 취약점 스캔 자동화 없음**: 현재는 수동으로 `npm audit`만 1회 확인(0건). CI에 `npm audit` / OWASP Dependency-Check를 정기 실행하도록 추가하는 것을 권장.

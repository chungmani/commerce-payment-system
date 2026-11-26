# Commerce Payment System 코드 컨벤션

작성일: 2026-11-26  
문서 버전: 1.0  
저장소 반영 위치: docs/CODE_CONVENTION.md

## 1. 목적과 적용 기준

이 문서는 commerce-payment-system에서 새로 작성하는 코드의 이름, 구조, 표현 방식과 리뷰 기준을 정한다. 혼자 구현하거나 Codex와 함께 작업할 때 같은 기준을 사용한다.

- 현재 build.gradle에서 확인한 기준은 Java Toolchain 17, Spring Boot 플러그인 4.2.0, Gradle Groovy DSL이다. 실제 애플리케이션 실행 호환성을 검증했다는 뜻은 아니다.
- 기본 패키지는 현재 시작 클래스의 com.example.commercepaymentsystem을 유지한다.
- 현재 의존성은 Web MVC, Data JPA, Security, Validation, MySQL Driver, Lombok이다.
- JWT 라이브러리, QueryDSL, Redis는 필요한 시점에 별도로 도입한다. 이 문서가 의존성을 추가하거나 설정했다는 뜻은 아니다.
- API의 경로·본문·응답·오류 코드는 docs/API_SPEC.md, DB 구조는 docs/erd/의 ERD를 함께 참고한다.
- 업무 정책은 요구사항과 최신 합의에 따른다. 문서가 충돌하면 차이를 확인하고 관련 문서를 함께 수정한다.
- 아래 규칙은 이 프로젝트의 선택이다. 공식 문서가 모든 이름·패키지·스타일을 강제한다는 의미는 아니다.

## 2. 기본 코드 스타일

| 항목 | 기준 |
|---|---|
| 문자 인코딩 | UTF-8 |
| 줄바꿈 | LF. Git의 기존 .gitattributes 설정을 함께 확인한다. |
| Java 들여쓰기 | 공백 4칸. 탭과 섞지 않는다. |
| 한 줄 길이 | 원칙적으로 120자 이내. 긴 URL·문자열 등은 가독성을 기준으로 예외를 허용한다. |
| 중괄호 | 여는 중괄호는 선언·조건과 같은 줄에 둔다. |
| 조건·반복문 | 실행문이 한 줄이어도 중괄호를 사용한다. |
| 공백 | 연산자 양옆, 쉼표 뒤에 공백을 둔다. |
| 파일 끝 | 마지막 줄에 개행을 둔다. |
| 불필요한 변경 | 작업과 관련 없는 파일 전체 포맷 변경은 함께 넣지 않는다. |

- 와일드카드 import를 사용하지 않는다. 사용하지 않는 import는 제거한다.
- 일반 import는 java → javax → jakarta → org → 기타 외부 라이브러리 → 프로젝트 패키지 순으로 그룹을 나눈다. 실제 사용하는 그룹만 작성한다. static import는 마지막 별도 그룹에 둔다.
- persistence·validation·servlet API는 현재 Spring 계열에 맞는 jakarta 패키지를 사용한다. javax.crypto 등 Java SE에서 제공하는 javax 패키지까지 기계적으로 바꾸지 않는다.
- IntelliJ의 Reformat Code와 Optimize Imports를 사용하되 프로젝트 규칙과 다르게 자동 변경되는 설정은 먼저 맞춘다.
- Checkstyle·Spotless 등 자동 검사 도구는 현재 설치되어 있다고 가정하지 않는다. 도입할 때 문서와 설정을 함께 추가한다.

## 3. 이름 규칙

### 3.1 공통 이름

| 대상 | 표기 | 예시 |
|---|---|---|
| 패키지 | 소문자, 도메인 단수형 | member, order, payment, point |
| 클래스·인터페이스·record | PascalCase | OrderService, PaymentRepository |
| 메서드·변수·필드 | lowerCamelCase | createOrder, orderAmount, paymentId |
| 상수 | UPPER_SNAKE_CASE | DEFAULT_PAGE_SIZE |
| enum 타입 | PascalCase | PaymentStatus |
| enum 값 | UPPER_SNAKE_CASE | PENDING, PAID, PARTIALLY_REFUNDED |
| DB 테이블 | ERD의 복수형 snake_case | orders, order_items, point_transactions |
| DB 컬럼 | ERD의 snake_case | order_id, created_at |
| API JSON | 명세의 lowerCamelCase | orderId, pgAmount, refundableQuantity |

- 패키지명에 하이픈·밑줄을 사용하지 않는다. 예: paymentmethod. payment-method는 패키지명으로 쓰지 않는다.
- 같은 개념은 같은 단어를 쓴다. 회원은 Member, 상품은 Product, 주문은 Order로 통일한다.
- 임시 변수에 data, obj, temp처럼 의미가 불명확한 이름을 남기지 않는다. 반복문의 i처럼 범위가 매우 좁은 관용 이름은 허용한다.
- 수량은 quantity, 금액은 amount, 개당 가격은 unitPrice, 상태는 status를 기본 용어로 사용한다.
- boolean 메서드는 isOrderable, hasRemainingStock, canCancel처럼 참·거짓의 의미를 드러낸다. API JSON 키는 명세를 우선하고 직렬화 결과를 확인한다.

### 3.2 역할별 이름

| 역할 | 기준 | 예시 |
|---|---|---|
| 컨트롤러 | 도메인 + Controller | OrderController |
| 서비스 | 도메인·업무 + Service | OrderService, PaymentConfirmationService |
| 저장소 | Entity + Repository | OrderRepository |
| Entity | 도메인 단수 | Order, OrderItem |
| 요청 DTO | 업무 + Request | OrderCreateRequest, RefundCreateRequest |
| 응답 DTO | 업무·표현 + Response | OrderDetailResponse, PaymentResponse |
| 외부 연동 | 대상 + Client | PortOneClient |
| 설정 | 목적 + Config | SecurityConfig, JpaAuditingConfig |
| 예외 | 의미 + Exception | BusinessException |
| 테스트 | 대상 + Test | OrderServiceTest |
| 통합 테스트 | 대상 + IntegrationTest | RefundIntegrationTest |

- 단순히 인터페이스를 만들기 위해 Service 인터페이스와 ServiceImpl을 한 쌍으로 만들지 않는다.
- Entity 필드의 기본 키는 id로 통일한다. API DTO에서는 orderId, paymentId처럼 자원을 드러낸다.
- 내부 paymentId와 외부 portonePaymentId는 이름과 타입의 의미를 구분한다. 둘을 같은 paymentId 변수로 섞지 않는다.

## 4. 패키지 구조

도메인별로 묶고 그 안에서 역할을 나눈다. 루트 기준 예시는 다음과 같다.

| 경로 | 책임 |
|---|---|
| domain/member/controller | 회원 HTTP 요청·응답 |
| domain/member/service | 회원 업무 처리 |
| domain/member/repository | 회원 DB 접근 |
| domain/member/entity | 회원 Entity와 관련 enum |
| domain/member/dto/request | 회원 요청 DTO |
| domain/member/dto/response | 회원 응답 DTO |
| domain/order/... | 주문 도메인에 같은 기준 적용 |
| domain/payment/... | 결제 도메인에 같은 기준 적용 |
| common/response | 공통 API 응답 |
| common/exception | 공통 오류 코드·예외·예외 처리기 |
| common/entity | 공통 생성·수정 시각 기반 클래스 |
| config | JPA auditing 등 애플리케이션 설정 |
| security | JWT 필터·인증 객체·Security 설정 |
| external/portone | PortOne Client와 외부 요청·응답 모델 |

- 위 경로는 기본 패키지 아래의 상대 경로다. 예: com.example.commercepaymentsystem.domain.order.service.
- 도메인은 member, product, cart, order, payment, refund, point를 먼저 사용한다. membership, subscription, paymentmethod 등은 도전 기능에서 필요할 때 만든다.
- SecurityConfig는 security에 둔다. 일반 설정은 config에 두어 같은 설정을 중복 생성하지 않는다.
- 모든 폴더와 빈 클래스를 미리 만들지 않는다. 실제로 필요한 역할만 생성한다.
- 여러 도메인에서 쓰인다는 이유만으로 모든 클래스를 common으로 옮기지 않는다. 업무의 주된 책임을 가진 도메인을 먼저 선택한다.
- 외부 PG 응답 모델은 API 소비자용 DTO와 분리한다.

## 5. 계층별 책임과 의존성

| 계층 | 담당 | 다른 계층에 맡기는 일 |
|---|---|---|
| Controller | HTTP 바인딩, 입력 검증 실행, 인증 회원 전달, 상태 코드·응답 구성 | 금액 계산, 포인트 변경, DB 직접 접근 |
| Service | 업무 흐름, 소유권·상태 검증, 트랜잭션 경계, 도메인 협력 | HTTP 요청·응답 객체 직접 취급 |
| Entity | 자신의 상태·수량·잔액에 대한 규칙과 상태 변경 | Repository 조회, 외부 API 호출 |
| Repository | 조회·저장, 쿼리, 필요한 잠금 | HTTP 오류 응답 생성, PG 호출 |
| 외부 Client | 외부 API 호출·응답 해석, 통신 오류 변환 | 주문·포인트 DB 상태의 최종 결정 |

- Controller에서 Repository를 직접 호출하지 않는다.
- Service에서 HttpServletRequest, HttpServletResponse, ResponseEntity를 사용하지 않는다. 웹훅 원본 본문과 헤더는 진입 계층에서 받아 검증에 필요한 값으로 전달한다.
- 생성자 주입을 사용하고 의존 필드는 final로 둔다. Lombok @RequiredArgsConstructor를 사용할 수 있다. 필드 @Autowired는 사용하지 않는다.
- Service가 다른 Controller를 호출하거나 순환 의존을 만들지 않는다. 순환이 생기면 업무 책임과 호출 방향을 다시 나눈다.
- 여러 도메인·외부 API를 조율하는 흐름은 필요한 경우 Facade로 분리한다. 이름은 PaymentFacade처럼 사용하며 일반 CRUD에 일괄 추가하지 않는다.
- 외부 호출을 조율하는 Facade에 전체 과정을 묶는 @Transactional을 붙이지 않는다. 실제 DB 작업을 수행하는 별도 Bean 또는 TransactionTemplate으로 경계를 분리한다.

## 6. DTO와 입력 검증

- 요청 DTO와 응답 DTO는 분리하고 Entity를 API 요청·응답으로 직접 사용하지 않는다.
- DTO는 public class와 private 필드를 기본으로 한다. 필요한 생성자·접근자를 명시하거나 Lombok으로 생성한다. 요청 바인딩과 실제 JSON 직렬화가 동작하는지 확인한다.
- DTO용 record는 단순하고 불변인 데이터 구조에 사용할 수 있다. 기존 DTO를 일괄 전환하지 않으며 관련 도메인 안에서는 같은 용도의 표현을 통일한다. Entity에는 record를 사용하지 않는다.
- 요청 DTO에는 @NotNull, @NotBlank, @Positive, @PositiveOrZero, @Size, @Email 등 구조·형식 검증을 둔다. 중첩 DTO·컬렉션 항목 검증에는 필요한 @Valid를 적용한다.
- Controller에서 @Valid를 사용해 검증을 실행한다. 컬렉션의 최소 크기와 ID 중복 등 추가 제약은 API 명세에 맞춘다.
- 누락을 구분해야 하는 숫자 요청 필드는 Long·Integer 같은 래퍼 타입과 @NotNull을 사용한다. 0이 기본으로 들어와 누락이 감춰지지 않게 한다.
- Entity 존재 여부, 소유권, 상태 전이, 재고·포인트 부족, 중복 이메일은 Service·도메인과 DB 제약으로 검증한다.
- 현재 회원 ID는 인증 정보에서 얻는다. 자기 자원 API의 요청 body에 memberId를 추가해 권한 판단에 사용하지 않는다.
- 금액·포인트 적립액·환불액 등 서버 계산 값은 요청 DTO에서 받지 않는다. 상품 가격은 주문 시 서버가 조회하고 스냅샷으로 저장한다.
- 응답 변환은 DTO의 from 정적 메서드 또는 필요한 전용 Mapper에 둔다. 단순 변환을 위해 매핑 라이브러리를 바로 추가하지 않는다.
- 변환 중 지연 로딩과 N+1이 발생하는지 확인한다. Controller에서 지연 로딩이 되도록 두고 쿼리 설계를 생략하지 않는다.
- 입력 DTO의 toString이나 Lombok @Data로 비밀번호·토큰·빌링키 원문이 로그에 노출되지 않게 한다.

## 7. Entity와 JPA

- Entity는 일반 클래스로 작성한다. public 또는 protected 기본 생성자를 두며, 기본 선택은 protected다. Lombok @NoArgsConstructor(access = AccessLevel.PROTECTED)를 사용할 수 있다.
- Entity 클래스·영속 필드는 final로 만들지 않는다. 의존성 주입 필드의 final 규칙과 구분한다.
- Entity에 @Data, 클래스 전체 @Setter, 연관 객체를 포함한 자동 toString을 사용하지 않는다.
- 상태 변경은 cancel, markPaid, decreaseStock, restoreUsedPoints처럼 의미 있는 메서드로 노출한다. 상태 enum을 아무 값으로 덮어쓰는 public setStatus는 만들지 않는다.
- 생성 시 필수값과 초기 상태를 정한다. Builder를 사용하더라도 ID·감사 시각·임의 상태를 자유롭게 주입하는 통로로 만들지 않는다.
- Entity enum은 @Enumerated(EnumType.STRING)으로 저장한다. enum 순번을 DB 값으로 저장하지 않는다.
- ManyToOne·OneToOne은 기본적으로 LAZY를 명시한다. LAZY만으로 모든 쿼리 문제가 해결된다고 가정하지 않고 실제 쿼리를 확인한다.
- 양방향 연관관계는 필요한 탐색이 있을 때 추가한다. 편의 메서드를 두어 양쪽 객체 상태를 맞춘다.
- cascade와 orphanRemoval은 실제 생성·삭제 생명주기가 함께인 경우에만 적용한다. 결제·환불·원장 이력이 연쇄 삭제되지 않게 한다.
- DB 테이블·컬럼·길이·nullable·UNIQUE·인덱스는 ERD와 맞춘다. Order Entity는 orders처럼 실제 테이블명을 명시해 예약어 충돌을 피한다.
- 중복 이메일·환불 멱등 키·구독 청구 기간 등 핵심 고유성은 조회 검사만으로 보장하지 않는다. DB 제약과 충돌 처리를 함께 설계한다.
- equals/hashCode를 모든 필드나 연관관계로 자동 생성하지 않는다. 식별자·영속성 생명주기를 고려해 필요한 경우에만 구현한다.
- 공통 감사 시각은 abstract BaseEntity와 @MappedSuperclass로 모으고 @CreatedDate·@LastModifiedDate를 사용한다. JpaAuditingConfig에서 auditing 활성화와 리스너 연결을 확인한다.
- 단순 조회가 필요할 때 fetch join·EntityGraph·DTO 조회를 목적에 맞게 사용한다. 컬렉션 fetch join과 페이지네이션을 무작정 함께 적용하지 않는다.
- JPQL 벌크 갱신은 영속성 컨텍스트의 기존 Entity와 달라질 수 있다. 사용할 때 flush·clear와 이후 재조회 범위를 의도적으로 정한다.

## 8. Service와 트랜잭션

- 트랜잭션은 Service의 업무 단위에 선언한다. Spring의 org.springframework.transaction.annotation.Transactional을 사용한다.
- 순수 조회에는 @Transactional(readOnly = true), 변경 작업에는 @Transactional을 명시한다. 외부 호출 조율 클래스에 읽기 전용 트랜잭션을 일괄 적용하지 않는다.
- readOnly는 쓰기 금지 보안 장치가 아니다. 조회 메서드가 Entity 상태를 변경하지 않도록 작성한다.
- 기본 프록시 방식에서는 같은 객체 내부 호출만으로 새 @Transactional 경계가 적용되지 않는다. private 메서드에 애너테이션만 붙여 외부 호출 전후의 커밋을 분리했다고 가정하지 않는다.
- DB 제약 오류는 save 호출 시점뿐 아니라 flush·커밋 시점에도 발생할 수 있다. 예외를 처리하는 경계가 실제 커밋까지 포함하는지 확인한다.
- 업무 실패는 RuntimeException을 상속한 BusinessException으로 표현한다. checked exception의 롤백이 필요하면 rollbackFor 등 적용 방식을 명시하고 검증한다.
- 예외를 catch하고 성공처럼 반환해 트랜잭션을 의도치 않게 커밋하지 않는다. 실패 결과를 별도 저장해야 하면 롤백할 작업과 기록할 작업의 경계를 구분한다.
- 주문 생성의 재고 차감·주문·주문 상품·결제 대기 생성은 같은 트랜잭션에서 처리한다.
- 결제 확정의 포인트 잔액·원장·상태 변경은 같은 트랜잭션에서 처리한다. 이미 주문 생성 시 차감한 재고는 다시 차감하지 않는다.
- 동시 수정 가능성이 있는 재고·포인트·환불 수량은 구체적인 잠금·조건부 갱신·고유 제약으로 보호한다. @Transactional만 붙였다고 동시성 문제가 해결되는 것은 아니다.
- 여러 행을 잠글 때는 업무에서 합의한 잠금 순서를 일관되게 적용한다. 교착 상태 재시도는 허용되는 동일 작업인지 확인한 범위에서만 수행한다.
- 조회 메서드는 findOrder, findOrders, 변경 메서드는 createOrder, cancelOrder처럼 업무를 드러낸다. 존재하지 않을 수 있는 조회의 Optional·예외 반환 계약도 호출자에게 명확하게 둔다.

## 9. 결제·환불·외부 API 규칙

이 절은 업무 전체를 재정의하지 않는다. 최신 API_SPEC.md의 처리 순서와 상태·응답 계약을 구현할 때 지킬 작성 원칙이다.

- 외부 PG 조회·승인·취소·빌링 호출은 DB 트랜잭션 밖에서 수행한다. 외부 호출을 감싼 DB 롤백이 카드 승인을 취소해 주지는 않는다.
- 결제 확정 요청과 웹훅은 같은 도메인 서비스를 사용한다. 인증·서명 검증과 HTTP 응답 매핑은 각 진입점에서 구분한다.
- 웹훅 서명은 파싱·재직렬화 전 원본 본문과 헤더로 검증한다. 본문의 승인 결과만 믿지 않고 외부 현재 상태를 재확인한다.
- 내부 상태 FAILED를 외부 승인 잔액 없음과 동일시하지 않는다. 결제 전 취소 후 지연 승인은 일반 실패 거부보다 외부 조회·보상 처리를 먼저 적용한다.
- PG 결과 불명과 확정 실패를 다른 결과로 표현한다. 타임아웃을 받았다는 이유만으로 새 주문·새 청구를 자동 생성하지 않는다.
- 동일 멱등 키·동일 작업의 재전송은 기존 결과로 수렴시킨다. 같은 환불 키에 다른 본문은 충돌로 처리한다.
- 외부 결과 확인 후 DB 상태가 달라질 수 있다. 상태 변경 직전에 잠금·조건부 갱신으로 내부 상태를 다시 검증한다.
- 보상 취소 결과와 재확인 필요 여부는 영속적으로 추적한다. 로그만 남기거나 FAILED 상태만 저장해 보상 완료를 나타내지 않는다.
- 이 과제의 환불은 DB 반영을 먼저 커밋하고 외부 취소를 호출한다. 외부 실패 후 이미 커밋한 재고·포인트를 롤백했다고 표현하거나 같은 환불을 다시 적용하지 않는다.
- refundableQuantity는 결제가 PAID 또는 PARTIALLY_REFUNDED일 때 잔여 수량, 나머지는 0이다. 응답값을 받았더라도 실제 환불 실행 시 재검증한다.
- 삭제된 빌링키는 자동 복원하지 않는다. 동일 키 재등록의 ACTIVE 200·DELETED/EXPIRED 409 계약을 따른다. 로컬 삭제와 외부 빌링키 폐기는 구분한다.
- 외부 Client의 통신 예외와 업무 결과를 구분하고 비밀값을 제거해 변환한다. 무제한 재시도와 무조건 성공하는 보상 처리를 가정하지 않는다.

## 10. 금액·포인트·수량·시간

| 값 | 기본 타입·표현 |
|---|---|
| DB Entity ID | Long |
| KRW 금액·포인트 | 정수 long, 누락·null이 의미 있으면 Long |
| 재고·수량 | int, 누락·null이 의미 있으면 Integer |
| 비율 | BigDecimal 또는 정수 분자·분모 |
| 생성·수정·승인 시각 | Instant, API에서는 UTC ISO 8601 |
| 구독 청구일·기간 경계 | LocalDate, Asia/Seoul 기준 |

- 금액 계산에 float·double을 사용하지 않는다. 비율 내림·마지막 환불 잔여액 보정은 명세대로 처리한다.
- BigDecimal은 문자열 또는 정확한 정수 값에서 생성한다. double 생성자로 비율을 만들지 않는다.
- 단가 × 수량, 금액 × 비율 분자 등 중간 연산의 범위도 확인한다. 필요한 곳은 Math.multiplyExact·addExact 또는 BigDecimal을 사용하고 범위 초과를 처리한다.
- 사용·적립·반환·회수는 원장 종류와 부호를 일관되게 사용한다. 원장과 잔액을 같은 트랜잭션에서 변경한다.
- 적립 회수로 인한 음수 포인트를 허용한다. 일반 적립·사용 입력 검증과 혼동해 음수 잔액을 임의로 0으로 보정하지 않는다.
- 주문 시 상품명·단가와 결제 시 적립액·필요한 비율은 스냅샷으로 관리한다. 현재 상품 가격·현재 등급으로 과거 환불을 재계산하지 않는다.
- 테스트할 업무 시각은 Clock으로 주입하는 방식을 우선한다. 서버 기본 시간대에 구독 청구일을 맡기지 않는다.
- DB 시각 매핑과 JDBC 시간대 설정이 Instant·UTC 계약을 유지하는지 통합 테스트에서 확인한다. LocalDateTime과 Instant를 시간대 없이 서로 변환하지 않는다.

## 11. 예외와 HTTP 응답

- 공통 업무 예외는 BusinessException, 오류 식별자는 ErrorCode로 통일한다. 구체적인 코드 값과 HTTP 상태는 API_SPEC.md를 따른다.
- 오류마다 새 예외 클래스를 만들지 않는다. 별도 데이터·복구 동작이 필요한 경우에만 세분화한다.
- REST Controller의 예외는 @RestControllerAdvice에서 공통 오류 응답으로 변환한다.
- Security 필터 단계의 인증·인가 오류는 AuthenticationEntryPoint·AccessDeniedHandler 등 해당 경계에서 처리한다. ControllerAdvice가 필터 예외까지 자동 처리한다고 가정하지 않는다.
- 오류 코드·HTTP 상태·사용자 메시지는 구분한다. 클라이언트는 메시지 문자열 대신 오류 코드로 분기할 수 있어야 한다.
- null 반환이나 빈 Optional을 그대로 성공 응답으로 보내 실패를 숨기지 않는다. 비어 있는 정상 목록은 200과 빈 배열로 반환한다.
- 204 응답에는 공통 JSON 본문을 넣지 않는다. 웹훅 200 응답 본문도 명세대로 비운다.
- 내부 예외 메시지·SQL·스택 트레이스·토큰·외부 원문을 사용자 응답으로 그대로 내보내지 않는다.

## 12. 로그·설정·주석

- SLF4J를 사용한다. System.out.println과 printStackTrace는 남기지 않는다.
- 로그는 문자열 덧셈 대신 파라미터 자리표시자를 사용한다. 식별자는 orderId, 내부 paymentId, refundId, webhook event ID 등 필요한 값만 남긴다.
- 비밀번호·JWT·API secret·원본 billingKey·카드 정보·웹훅 서명은 로그에 남기지 않는다. 요청 DTO나 외부 응답 전체를 통째로 기록하지 않는다.
- INFO는 핵심 업무 완료, WARN은 예상한 거부·후속 확인 필요, ERROR는 예상하지 못한 장애·지속적인 정합성 복구 실패에 사용한다. 같은 예외를 모든 계층에서 중복 기록하지 않는다.
- 비밀 설정은 환경 변수·별도 비밀 관리 수단을 사용한다. 저장소에는 실제 비밀값을 커밋하지 않는다.
- 설정은 현재 application.properties를 기준으로 관리한다. 목적 없이 YAML로 전환하거나 같은 키를 두 파일에 중복 정의하지 않는다.
- 여러 설정을 묶어 관리할 필요가 생기면 @ConfigurationProperties를 사용한다. 운영·로컬·테스트 설정은 실행 환경별로 구분한다.
- 주석은 코드가 무엇을 하는지 반복하기보다 이유·정책·예외를 설명한다. 특히 내림 보정, 음수 잔액 허용, 트랜잭션 분리 이유를 적는다.
- TODO는 구체적인 작업과 조건을 남긴다. 사용하지 않는 코드를 주석으로 보관하지 않는다.

## 13. 테스트 작성 기준

- JUnit 5를 사용하고 테스트 메서드는 한국어 @DisplayName으로 기대 동작을 드러낸다. 메서드 이름은 createOrder_whenStockIsInsufficient_throwsException처럼 조건과 결과를 표현한다.
- 테스트 내부는 given → when → then 순서로 구성한다. 복잡하지 않은 테스트는 구획 주석을 생략할 수 있다.
- 업무 계산·상태 전이는 단위 테스트, DB 제약·잠금·트랜잭션·원장 정합성은 통합 테스트로 확인한다.
- Controller 테스트에서는 입력 검증·인증·소유권·상태 코드·JSON을 확인한다. Service를 모킹한 테스트로 DB 정합성을 검증했다고 표현하지 않는다.
- 외부 PG는 통제 가능한 테스트 대역으로 정상·실패·타임아웃을 재현한다. 자동 테스트가 실제 유료 결제를 발생시키지 않게 한다.
- 외부 연동 검증은 별도 테스트 환경·비밀값으로 수행하고 실행한 범위를 기록한다.
- MySQL의 동시성·잠금·고유 제약을 확인할 때는 같은 계열 DB를 사용한다. H2 결과만으로 MySQL 동작까지 보장하지 않는다. 테스트용 도구는 필요한 시점에 도입한다.
- 결제 테스트는 중복·역순 웹훅, 결제 전 취소 후 지연 승인, 재고·포인트 중복 방지, 부분 환불 내림 오차와 실제 커밋 이후 외부 실패를 포함한다.
- 트랜잭션 테스트의 자동 롤백 때문에 실제 커밋 오류나 DB 커밋 후 외부 호출 순서를 놓치지 않도록 테스트 경계를 설계한다.
- 테스트 간 실행 순서·공유 데이터·Thread.sleep에 의존하지 않는다. 동시성 테스트는 실제 겹침과 최종 DB 값을 확인한다.
- Windows에서는 Gradle Wrapper로 .\gradlew.bat test를 실행한다. 실행하지 못한 테스트는 미실행 사유를 기록하며 성공했다고 쓰지 않는다.

## 14. Git과 문서 변경

- 기존 브랜치 전략을 확인하고 따른다. 코드 컨벤션을 추가하면서 main·develop 구조를 임의로 바꾸지 않는다.
- 커밋은 한 가지 목적을 중심으로 나눈다. 기존 초기 커밋에서 사용한 type: 설명 형식을 이어간다.
- 기능은 feat, 수정은 fix, 구조 개선은 refactor, 테스트는 test, 문서는 docs, 빌드·환경은 chore를 사용한다.
- 예: docs: 코드 컨벤션 작성. 커밋·push·merge는 사용자가 요청한 범위에서 수행한다.
- API 계약·상태·오류 코드가 바뀌면 API_SPEC.md, DB 구조·제약이 바뀌면 ERD를 함께 갱신한다.
- 작업 결과는 PROJECT_CONTEXT.md에 완료 내용·검증 결과·미해결 사항으로 구분해 기록한다. 정책을 적었다는 이유만으로 구현 완료라고 쓰지 않는다.
- 컨벤션에 예외가 필요하면 이유를 설명하고 관련 범위에 일관되게 적용한다. 설명 없이 다른 스타일을 섞거나 관련 없는 파일까지 일괄 수정하지 않는다.

## 15. 변경 전후 확인할 핵심 항목

- 이름·패키지·DTO가 기존 도메인과 일관적인가?
- 입력 형식 검증과 업무 검증·소유권 확인이 적절한 계층에 있는가?
- Entity가 그대로 응답에 노출되거나 불필요한 Setter·연관관계 로그가 생기지 않았는가?
- 외부 PG 호출과 DB 트랜잭션 경계가 분리되어 있는가?
- 중복·동시 요청에서 재고·포인트·환불을 한 번만 반영하는가?
- 확정 실패·외부 결과 불명·보상 필요 상태가 구분되는가?
- 금액·시간·조회 시점의 파생값이 명세와 일치하는가?
- 변경 범위에 맞는 검증을 수행하고 문서에 실제 결과를 기록했는가?

## 16. Codex와 함께 적용하기

AGENTS.md의 작업 시작 전 항목에 다음 문장을 추가하면 이 기준을 찾기 쉽다.

> 코드 작성·리뷰 전 docs/CODE_CONVENTION.md를 읽고 해당 규칙을 따른다. API 계약과 업무 정책은 docs/API_SPEC.md 및 최신 프로젝트 합의를 함께 확인한다.

PROJECT_CONTEXT.md에는 다음과 같이 기록할 수 있다.

> docs/CODE_CONVENTION.md에 명명·패키지·계층·DTO·JPA·트랜잭션·외부 결제·테스트 기준을 정리했다. 현재 프로젝트 소스·빌드 설정을 참고해 문서를 작성했으며, 컨벤션에 따른 소스 변경이나 자동 검사 도구 도입은 수행하지 않았다.

이 문서의 생성은 실제 저장소 파일 수정·설정 적용·커밋 완료를 뜻하지 않는다. 문서를 저장소에 추가하고 위 기록을 반영한 뒤 구현에 적용한다.

## 17. 공식 참고 문서

- [Spring Framework: @Transactional](https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/annotations.html) — 선언적 트랜잭션과 프록시 호출 경계.
- [Spring Data JPA: Auditing](https://docs.spring.io/spring-data/jpa/reference/auditing.html) — 감사 시각과 auditing 설정.
- [Jakarta Persistence 3.2 사양](https://jakarta.ee/specifications/persistence/3.2/jakarta-persistence-spec-3.2) — Entity 생성자·매핑·연관관계·영속성 동작 참고. 실제 적용 사양은 의존성 해석 결과를 함께 확인한다.
- [PortOne V2 웹훅 연동](https://developers.portone.io/opi/ko/integration/webhook/readme-v2?v=v2) — 서명과 이벤트 처리.

공식 문서는 프레임워크·외부 연동의 근거다. 공백 4칸, 도메인 패키지, DTO 이름, Facade 도입 기준 등은 이 프로젝트가 선택한 작성 규칙이다. 의존성을 변경하면 실제 버전에 맞는 문서를 다시 확인한다.

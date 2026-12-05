# Commerce Payment System 프로젝트 현황

## 1. 프로젝트 개요

- 프로젝트명: commerce-payment-system
- 목적: 이전 커머스 프로젝트 경험을 바탕으로 결제 시스템을 직접 설계하고 재구현한다.
- 학습 방식: 사용자가 먼저 설계하고 구현하며, AI는 설명·힌트·리뷰를 제공한다.
- 진행 범위: 기본기 향상 과정은 생략하고 필수 기능부터 진행한다.
- 최종 목표: 필수 기능 완성 후 도전 기능까지 확장한다.

## 2. 과제 문서

https://app.notion.com/p/Spring-5-CH-4-1-41c6c05532ae80dda084c14dd369549f

아래 요구사항은 확인한 과제 문서를 요약한 것이다.
구현할 때는 해당 단계의 상세 요구사항과 현재 코드를 함께 확인한다.

## 3. 구현 목표

### 필수 기능

- 회원가입·로그인 및 Spring Security + JWT 인증/인가
- 상품 목록·상세 조회
- 카테고리·가격 등 다중 조건 검색, 정렬, 페이지네이션
- 장바구니 담기·조회·수량 변경·삭제·비우기
- 주문서 미리보기, 주문 생성·조회·결제 전 취소
- 주문 생성 시 재고 선차감
- PortOne V2 및 KG이니시스 연동
- 카드 단독, 포인트 + 카드, 포인트 전액 결제
- 웹훅과 클라이언트 결제 확정 요청의 멱등 처리
- 포인트 사용·적립·사용복구·적립회수 원장 관리
- 부분 환불과 전액 환불

### 도전 기능

- 멤버십 등급별 포인트 적립
- 결제·환불에 따른 누적 금액과 등급 갱신
- 빌링키 기반 구독 시작·조회·해지
- 스케줄러 기반 정기 결제
- AWS 배포와 HTTPS 적용
- GitHub Actions 기반 CI/CD

## 4. 현재 기술 선택

### 프로젝트 생성 시 선택한 의존성

- Spring Web
- Spring Data JPA
- MySQL Driver
- Validation
- Spring Security
- Lombok

### 추후 추가할 항목

- JWT 라이브러리: 사용할 예정이며 아직 추가하지 않았다.
- QueryDSL: 사용할 예정이며 아직 추가하지 않았다.
- Redis: 사용 목적과 도입 시점은 미정이다.

JWT 라이브러리 종류와 버전, QueryDSL 배포판과 설정은 아직 확정하지 않았다.

Java, Spring Boot, Gradle의 실제 버전은 build.gradle과 Gradle Wrapper를 확인해야 한다.
이전 프로젝트의 버전을 현재 프로젝트 버전으로 가정하지 않는다.

## 5. 과제 기준 주요 정책

아래는 과제 요구사항이다.
현재 코드에 구현되었다는 의미는 아니다.

### 주문

- 주문 생성 시 상품 재고를 선차감한다.
- 일부 상품의 재고가 부족하면 주문 생성 트랜잭션 전체를 롤백한다.
- 주문과 결제 대기 레코드를 함께 생성한다.
- 주문 상품에는 상품명과 주문 시점 가격 스냅샷을 저장한다.
- PortOne 결제 ID는 서버에서 채번한다.
- 장바구니 정리는 주문 생성이 아닌 결제 완료 시점에 수행한다.
- 결제 실패나 결제 전 취소 시 주문을 취소하고 재고를 복구한다.
- 실패한 주문의 재결제는 새 주문 생성으로 처리한다.

### 결제

- 서버가 PortOne에서 실제 결제 상태와 승인 금액을 조회하고 검증한다.
- PG 실결제 금액은 주문 총액에서 사용 포인트를 뺀 금액이다.
- PG 실결제 금액이 0원이면 결제창 호출과 PortOne 결제 조회를 생략한다.
- 포인트의 실제 사용·적립은 결제 확정 트랜잭션에서 반영한다.
- 기본 적립액은 PG 실결제 금액의 1%이며 정수 단위로 내림한다.
- 결제 완료 시 재고를 다시 차감하지 않는다.
- 클라이언트 확정 요청과 웹훅은 같은 결제 처리 로직을 사용한다.
- 요청 순서 변경이나 중복 수신으로 상태·재고·포인트가 중복 반영되지 않아야 한다.

### 웹훅과 외부 오류

- 웹훅 서명을 검증한다.
- 웹훅 본문의 결제 결과만 신뢰하지 않고 PortOne에서 재조회한다.
- 외부 결제 성공 후 내부 확정이 실패한 경우 보상 취소를 처리한다.
- 타임아웃이나 조회 실패는 실제 결제 실패와 구분한다.
- 결과가 불명확한 거래의 재조회·복구 방법은 상세 설계가 필요하다.

### 환불과 포인트

- 환불 단위는 주문 상품과 수량이다.
- 환불 금액은 서버가 주문 가격 스냅샷을 기준으로 계산한다.
- 결제 당시 포인트·PG 결제 비율로 환불 금액을 분리한다.
- 마지막 환불에서는 수단별 잔여 금액을 사용해 내림 오차를 보정한다.
- 환불 대상 수량만큼 재고를 복구한다.
- 사용 포인트 반환과 적립 포인트 회수를 원장과 잔액에 함께 반영한다.
- 적립분 회수로 인한 포인트 음수 잔액을 허용한다.
- 음수 포인트를 이유로 PG 환불액을 공제하지 않는다.
- 부분 환불 시 주문완료 상태를 유지하고, 전액 환불 시 주문취소로 변경한다.

### 이 과제의 환불 처리 순서

- DB 변경을 먼저 커밋한 뒤 트랜잭션 밖에서 PG 취소를 호출한다.
- PG 취소 실패 시 환불 상태를 실패로 변경하고 후속 확인 정보를 기록한다.
- 이미 반영한 포인트와 재고를 다시 중복 반영하지 않는다.
- 이 순서는 과제의 학습용 정책이다.
- 서버 중단 구간의 복구, 외부 취소 재처리 등 운영 환경의 보완 설계는 별도로 검토한다.

## 6. 완료한 작업

- 2026-12-05: 사용자 요청으로 MemberService의 UTF-8 72바이트 초과 검사에 BCrypt 입력 제한을 설명하는 한 줄 주석을 추가했다. 동작 코드는 변경하지 않았고 diff 형식만 검사했다. 빌드·테스트는 실행하지 않았다.
- 2026-12-05: 사용자 요청으로 PasswordEncoderConfig의 Bean 등록 메서드에 BCrypt 단방향 해시 인코더의 역할을 설명하는 한 줄 주석을 추가했다. 동작 코드는 변경하지 않았고 diff 형식만 검사했다. 빌드·테스트는 실행하지 않았다.
- 2026-12-04: 사용자 요청으로 API_SPEC.md 전체의 오류 코드를 ErrorCode에 반영했다. 기존 11개 코드의 이름·HTTP 상태·메시지는 유지하고 누락된 49개에 사용자용 메시지를 추가해 총 60개로 구성했다. 인증·상품·장바구니·포인트·주문·결제·환불·웹훅 및 V2 결제 수단·구독 코드를 포함한다. 명세의 코드·HTTP 상태 조합과 대조해 누락·불일치·중복이 없음을 확인했고 기존 GlobalExceptionHandlerTest 18개가 통과했다. 코드 정의 추가이며 각 업무에서 예외를 발생시키는 처리나 Security·DB 제약 예외 매핑을 구현한 것은 아니다. API 명세와 업무 정책은 변경하지 않았다.
- 2026-12-03: 사용자 요청으로 GlobalExceptionHandlerTest에 성공 응답 JSON 구조, 여러 필드의 검증 실패, 정상 요청 본문 전달 테스트 3개를 추가했다. 성공 응답의 success=true·data·timestamp 및 error 부재, 이름·이메일 오류의 field/reason 쌍이 순서와 관계없이 모두 반환되고 거부된 이메일 원문이 노출되지 않는지, RequiredRequestBodyAdvice를 거쳐 정상 본문이 DTO로 변환·전달되는지를 확인했다. 테스트 전용 DTO·경로만 추가했으며 운영 코드·의존성은 변경하지 않았다. 기존 테스트를 포함한 18개가 통과했다. 전체 애플리케이션·DB·Security 통합 검증과 Optional 본문 요청 테스트는 별도 후속 범위다.
- 2026-12-03: 사용자 승인 후 필수 본문 누락 테스트와 RequiredRequestBodyAdvice를 추가했다. Spring의 RequestBodyAdviceAdapter를 사용해 필수 @RequestBody가 비어 있으면 BusinessException(MISSING_REQUEST_VALUE)을 발생시키고 기존 전역 처리기로 HTTP 400 공통 응답을 만든다. required=false 및 Optional 등 선택적 인자는 제외한다. 기존 JSON 문법 오류의 INVALID_REQUEST_BODY 처리를 유지하고, 선택적 본문 누락 허용·빈 JSON 객체의 필드 누락 INVALID_INPUT_VALUE 테스트도 추가했다. 대상 테스트 15개가 통과했다. 기존 GlobalExceptionHandler의 사용자 변경은 수정하지 않았다. 전체 애플리케이션·DB·Security 통합 검증은 후속 작업이다.
- 2026-12-03: 사용자 요청으로 GlobalExceptionHandlerTest에 정적 리소스 누락 404 테스트를 추가했다. 별도의 테스트 전용 MVC 설정에 리소스 경로를 등록하고, 실제 ResourceHttpRequestHandler가 NoResourceFoundException을 발생시키며 HTTP 404·URL_NOT_FOUND 공통 응답을 반환하는지 검증한다. 테스트 설정은 @TestConfiguration으로 격리하고 컨텍스트를 종료한다. 운영 코드·의존성은 변경하지 않았다. 최초 classpath 전체 경로 설정은 Spring의 위치 제한으로 실패해 테스트 전용 하위 경로로 수정했으며, 최종적으로 기존 테스트를 포함한 12개가 통과했다. 필수 본문 누락의 명세·구현 차이와 전체 애플리케이션 검증은 남아 있다.
- 2026-12-03: 사용자 요청으로 GlobalExceptionHandlerTest에 필수 요청 헤더 누락 테스트와 테스트 전용 경로를 추가했다. 테스트용 X-Test-Header 없이 요청하면 HTTP 400·MISSING_REQUEST_VALUE, 정해진 메시지·details=null·timestamp 및 data 필드 부재가 반환되는지 검증한다. 운영 코드·의존성은 변경하지 않았고 기존 테스트를 포함한 11개가 통과했다. 인증 헤더·Security 필터 검증과는 별개이며 정적 리소스 404 등 나머지 검증은 후속 작업이다.
- 2026-12-03: 사용자 요청으로 GlobalExceptionHandlerTest에 예상하지 못한 예외의 500 응답 테스트와 테스트 전용 경로를 추가했다. IllegalStateException 발생 시 HTTP 500·INTERNAL_SERVER_ERROR, 정해진 메시지·details=null·timestamp 및 data 필드 부재를 검증하고, 예외의 테스트용 내부 메시지가 응답 본문에 포함되지 않는지 확인한다. 운영 코드·의존성은 변경하지 않았고 기존 테스트를 포함한 10개가 통과했다. 필수 헤더 누락·정적 리소스 404 등 나머지 처리기 검증은 후속 작업이다.
- 2026-12-03: 사용자 검토·승인 후 GlobalExceptionHandlerTest에 등록되지 않은 URL 요청 테스트를 추가했다. HTTP 404·URL_NOT_FOUND와 정해진 메시지·details=null·timestamp 및 data 필드 부재를 검증한다. standaloneSetup에서 NoHandlerFoundException 처리 경로를 확인했으며 정적 리소스의 NoResourceFoundException 처리는 이번 범위에 포함하지 않는다. 운영 코드·의존성은 변경하지 않았고 기존 테스트를 포함한 9개가 통과했다. 나머지 처리기 검증은 후속 작업이다.
- 2026-12-03: 사용자 검토·승인 후 GlobalExceptionHandlerTest에 text/plain 본문을 DTO 요청 경로로 보내는 테스트를 추가했다. HTTP 415·UNSUPPORTED_MEDIA_TYPE와 정해진 메시지·details=null·timestamp 및 data 필드 부재를 검증한다. 운영 코드·의존성은 변경하지 않았고 기존 테스트를 포함한 8개가 통과했다. 나머지 처리기 검증은 후속 작업이다.
- 2026-12-03: 사용자 검토·승인 후 GlobalExceptionHandlerTest에 GET 경로로 POST 요청을 보내는 테스트를 추가했다. HTTP 405·METHOD_NOT_ALLOWED, Allow 헤더의 GET 포함, 공통 실패 응답을 검증한다. 운영 코드·의존성은 변경하지 않았고 기존 테스트를 포함한 7개가 통과했다. 나머지 처리기 검증은 후속 작업이다.
- 2026-12-03: 사용자 검토·승인 후 GlobalExceptionHandlerTest에 숫자 쿼리 파라미터의 타입 변환 실패 테스트를 추가했다. quantity=abc 요청이 HTTP 400·INVALID_INPUT_VALUE, 정해진 메시지·details=null·timestamp 및 data 필드 부재로 응답하는지 검증한다. 운영 코드·의존성은 변경하지 않았고 기존 테스트를 포함한 6개가 통과했다. 나머지 처리기 검증은 후속 작업이다.
- 2026-12-03: 사용자 검토·승인 후 GlobalExceptionHandlerTest에 필수 쿼리 파라미터 누락 테스트와 테스트용 GET 경로를 추가했다. quantity 없이 요청하면 HTTP 400·MISSING_REQUEST_VALUE, 정해진 메시지·details=null·timestamp 및 data 필드 부재가 반환되는지 검증한다. 운영 코드·의존성은 변경하지 않았으며 기존 테스트를 포함한 5개가 통과했다. 나머지 처리기 검증은 후속 작업이다.
- 2026-12-03: 사용자 검토·승인 후 GlobalExceptionHandlerTest에 닫는 중괄호가 없는 JSON 요청 테스트를 추가했다. HTTP 400·INVALID_REQUEST_BODY, 정해진 안내 메시지, details=null, timestamp 및 data 필드 부재를 검증한다. 기존 테스트용 경로를 사용했으며 운영 코드·의존성은 변경하지 않았다. 기존 테스트를 포함한 4개가 통과했고, 나머지 처리기 검증은 후속 작업이다.
- 2026-12-02: 사용자 검토·승인 후 GlobalExceptionHandlerTest에 @Valid 입력 검증 실패 테스트와 테스트 전용 DTO·컨트롤러 메서드를 추가했다. 공백 이름 요청이 HTTP 400·INVALID_INPUT_VALUE로 변환되고 details.violations에 필드명·이유가 담기며 rejectedValue 필드가 없는지 확인한다. 운영 코드·의존성은 변경하지 않았다. 업무 예외 테스트를 포함한 3개 테스트가 통과했으며 본문 파싱 등 나머지 처리기 검증은 후속 작업이다.
- 2026-12-02: 사용자 검토·승인 후 GlobalExceptionHandlerTest에 업무 예외의 상세 정보 유무를 확인하는 MockMvc 테스트 2개를 추가했다. HTTP 409/400, 공통 실패 응답의 코드·메시지·상세 정보·timestamp를 검증한다. standaloneSetup을 사용하며 DB·Security 필터·전체 애플리케이션 설정은 검증 범위에 포함하지 않는다. 기존 운영 코드의 변경 사항은 수정하지 않았다. 입력 검증·본문 파싱 등 나머지 처리기의 테스트는 후속 작업이다.
- 2026-12-02: 사용자 요청으로 공통 500 처리기를 검토하고 한 줄 주석을 추가했다. INTERNAL_SERVER_ERROR·details=null 응답에서 내부 예외 원문을 노출하지 않는 점을 확인했다. 서버 오류 로그가 아직 없으며, 포괄 Exception 처리가 미처리 Spring 요청 오류까지 500으로 바꾸는 경계는 추가 검토가 필요하다. 동작 변경 없이 diff 검사만 수행했으며 빌드·HTTP 테스트는 실행하지 않았다.
- 2026-12-02: NoHandlerFoundException·NoResourceFoundException 처리의 URL_NOT_FOUND·404 매핑을 소스 검토하고 각 처리기에 한 줄 주석을 추가했다. 사용하지 않는 org.apache.coyote.Response import는 남아 있다. 이번 작업은 주석·기록만 변경했으며 diff 검사를 수행하고 빌드·HTTP 테스트는 실행하지 않았다.
- 2026-12-02: 사용자가 작성한 415 처리기의 예외 타입·UNSUPPORTED_MEDIA_TYPE 매핑·공통 실패 응답 구성을 검토하고 한 줄 설명 주석을 추가했다. 동작 코드는 변경하지 않았다. diff 검사를 수행했으며 빌드·HTTP 테스트는 실행하지 않았다.
- 2026-12-02: 사용자 요청으로 405 처리기에 한 줄 역할 주석과 지원 메서드 조회·응답 빌더·Allow 헤더 설정·본문 반환의 설명 주석을 추가했다. 동작은 변경하지 않았으며 diff 검사를 수행하고 빌드·HTTP 테스트는 실행하지 않았다.
- 2026-12-02: 사용자 요청으로 타입 변환 실패 처리기에 한 줄 주석을 추가했다. 검토 중 @ExceptionHandler의 MethodArgumentTypeMismatchException과 메서드 인자의 MethodArgumentNotValidException이 불일치함을 확인했다. 타입 수정과 실행 검증은 남아 있으며 이번에는 주석·기록만 변경하고 diff 검사만 수행했다.
- 2026-12-02: 사용자 요청으로 필수 쿼리 파라미터 누락 처리기에 한 줄 설명 주석을 추가했다. 동작 코드는 변경하지 않았으며 diff 검사만 수행하고 빌드·HTTP 테스트는 실행하지 않았다.
- 2026-12-02: 사용자가 작성한 HttpMessageNotReadableException 처리에 설명 주석을 추가하고 전역 처리기의 클래스 설명을 갱신했다. 현재 본문 해석 실패는 HTTP 400·INVALID_REQUEST_BODY·details=null로 응답하며 내부 파싱 원문은 포함하지 않는다. 필수 본문 누락을 MISSING_REQUEST_VALUE로 구분하는 처리는 아직 미구현이다. 이번 작업은 주석·진행 기록만 변경했으며 diff 검사를 수행하고 빌드·HTTP 테스트는 실행하지 않았다.
- 2026-12-01: 사용자 요청으로 공통 응답·예외처리 7개 클래스에 역할, 제네릭, 상세 정보 전달, 입력값 비노출 및 검증 오류 변환에 관한 설명 주석을 추가했다. 동작 코드는 변경하지 않았다. 문서·소스 diff와 주석 제외 코드 동일성을 검사하며, 주석만 변경하므로 빌드·실행 테스트는 수행하지 않는다. 잘못된 JSON 등 추가 예외 처리는 아직 후속 작업이다.
- 2026-11-27: 사용자 요청으로 CODE_CONVENTION.md의 import 순서·그룹 강제 규칙을 해제했다. 정렬은 IntelliJ Optimize Imports 설정에 맡기며, 와일드카드 import 금지·미사용 import 제거 규칙은 유지한다. 문서 diff 검사만 수행했으며 소스·IDE 설정은 변경하지 않았다.
- IntelliJ에서 프로젝트 생성
- GitHub 저장소 생성
- 로컬 프로젝트에 원격 저장소 등록
- README.md 생성
- 기본 프로젝트 파일의 초기 커밋 완료
- 초기 커밋 메시지: chore: 프로젝트 초기 설정
- IntelliJ에서 Codex 선택 메뉴 확인

## 7. 설계 진행 상황

2026-12-01 원본 장바구니 추적 합의: order_items.source_cart_item_id에 원본 cartItemId를 보존하는 논리 참조를 채택했다. 물리 FK는 두지 않아 원본 항목 삭제 후에도 주문 이력을 보존한다. 결제 완료 시 회원 소유 원본 ID 항목만 삭제하고, 삭제 후 같은 상품을 새 ID로 다시 담은 항목은 유지한다. API_SPEC.md와 BUSINESS_RULES.md에 반영했으며 ERD V1·V2 PNG 반영, 동시 처리 설계와 소스 구현·검증은 남아 있다.

2026-12-01 장바구니 정책 합의: 결제 완료 시 주문에 사용한 원본 장바구니 항목은 수량 변경 여부와 관계없이 행 전체를 삭제하고, 주문하지 않은 다른 항목은 유지한다. 장바구니 변경은 주문 스냅샷에 영향을 주지 않는다. 원본 항목 추적·삭제 후 재담기 구분·동시 처리의 저장 구조는 아직 미정이다. API_SPEC.md와 BUSINESS_RULES.md에 반영했으며 소스·ERD 변경이나 실행 테스트는 수행하지 않았다.

2026-12-01 상품 정책 합의: 카테고리는 LIVING(생활용품), FOOD(식품), FASHION(패션), ELECTRONICS(전자제품) 네 가지로 확정하고 API_SPEC.md와 BUSINESS_RULES.md에 반영했다. 문서만 변경했으며 상품 코드·데이터·ERD는 변경하지 않았다.

2026-12-01 페이지 정책 합의: API_SPEC.md 2.6절의 page 기본 1, size 기본 20·최대 100, 잘못된 범위 400, 빈 결과·범위 초과 페이지 200, 내부 page - 1 변환과 정렬 동률 ID 기준을 채택했다. 문서만 반영했으며 구현·테스트는 수행하지 않았다.

2026-12-01 인증 정책 합의: Access Token 유효기간은 3600초(1시간)로 확정했다. 만료 후에는 다시 로그인한다. Refresh Token은 추후 별도 설계하며, 도입 시 Access Token 유효기간 단축 여부와 갱신·폐기 정책을 함께 재검토한다. 가입 비밀번호는 8~64자, BCrypt 사용 시 UTF-8 기준 72바이트 이하로 검증하기로 확정했다. 전화번호는 010-1234-5678 형태의 국내 휴대폰 번호·최대 20자로 검증하며 하이픈 없는 입력은 400 INVALID_INPUT_VALUE로 거부한다. 이번 변경은 문서에만 반영했으며 JWT·비밀번호·전화번호 검증 기능 구현·테스트는 수행하지 않았다.

2026-12-01 API 계약 합의: URL의 버전 구분을 제거하고 `/api`를 사용한다. DTO 필드명과 성공·실패 응답 필드 구조를 API_SPEC.md의 현재 형식으로 채택했다. 명세의 경로·Location·상태 조회 URI 예시를 함께 변경했다. 204 및 웹훅 정상 200은 본문 없이 반환하기로 확정했다. 오류 코드·HTTP 상태도 채택하고, 명세 2.5절에 기존 ErrorCode 및 토큰 인증 오류를 포함한 공통 코드의 이름·조건을 정의했다. 중복 환불 POST의 완료·진행/미확인·실패 응답은 BUSINESS_RULES.md에 맞춰 409로 동기화하고 최초 PG 취소 실패의 502/503과 구분했다. API_SPEC.md는 개정 1.2로 갱신했다. 이번 변경은 문서에만 반영했으며 소스와 실제 HTTP 동작은 변경·검증하지 않았다. 문서 diff·JSON 문법·오류 코드의 HTTP 상태 일관성을 검사했으며, 나머지 미해결 정책과 실제 예외 매핑 구현·검증은 남아 있다.

필수 기능 0단계의 다음 7가지 다이어그램 초안을 작성했다.

1. 상품 주문 + 재고 선차감
2. 일반 카드 결제
3. 포인트 + 카드 복합 결제
4. 포인트 전액 결제
5. 웹훅과 클라이언트 확정 요청의 멱등 동기화
6. 부분 환불
7. 포인트 잔액·원장 동기화와 음수 잔액 처리

이 다이어그램은 AI가 작성한 검토용 초안이다.
잠금 방식, 예외 처리, 복구 방법 등은 아직 최종 설계로 확정하지 않았다.
PNG 파일의 저장소 포함 여부도 확인이 필요하다.

### ERD 초안

2026-11-26에 `docs/erd/`의 V1·V2 PNG를 직접 열어 테이블 구성과 관계선을 확인했다.

- [V1 ERD](erd/ERD_V1.png): 필수 기능 범위의 11개 테이블이다.
  - `members`, `products`, `carts`, `cart_items`, `orders`, `order_items`, `payments`, `refunds`, `refund_items`, `point_transactions`, `webhook_events`
- [V2 ERD](erd/ERD_V2.png): V1의 11개 테이블에 멤버십·구독 관련 6개를 추가한 전체 17개 테이블이다.
  - 추가 테이블: `membership_grades`, `member_memberships`, `payment_methods`, `subscription_plans`, `subscriptions`, `subscription_invoices`
- 필수 기능 설계·구현에서는 V1을 기준으로 참고하고, 도전 기능 확장에서는 V2를 함께 참고한다.

두 ERD 모두 구현 전 검토용 초안이며, 최종 스키마 확정이나 DB·Entity 구현 완료를 의미하지 않는다.
컬럼 정의, 제약조건, 관계 및 흐름도·요구사항과의 정합성은 후속 상세 검토가 필요하다.
그림 하단에서 참조하는 `ERD_V1.md`·`ERD_V2.md`는 현재 `docs/erd/`에서 확인되지 않아, 타입 길이·정밀도와 복합 UNIQUE의 상세 내용은 확인하지 못했다.

## 8. 개발 환경 현황

- Windows와 IntelliJ 사용
- Docker Desktop 실행 가능
- 기존 프로젝트의 MySQL 등 Docker 리소스를 정리했다고 사용자에게 확인했다.
- 이번 프로젝트용 MySQL·Redis 컨테이너는 아직 생성하지 않았다.
- 이번 프로젝트의 DB 연결 설정과 구동 검증은 아직 확인하지 않았다.

기존 리소스를 정리했다는 기록만으로 컨테이너·이미지·볼륨이 모두 삭제되었다고 가정하지 않는다.

## 9. 확인하거나 결정할 사항

- 실제 Java·Spring Boot·Gradle 버전
- 현재 브랜치와 초기 커밋의 원격 push 여부
- main·develop 및 기능 브랜치 운영 방식
- ERD와 API 명세
- 패키지 구조와 공통 응답·예외 처리 방식
- JWT 라이브러리와 토큰 정책
- QueryDSL 의존성과 Q클래스 생성 설정
- Redis 사용 목적
- 동시 요청 보호와 중복 처리 방지의 구체적인 구현
- 외부 결제·취소 결과가 불명확할 때의 복구 방법
- 멤버십과 구독의 세부 정책

## 10. 다음 작업

- 결제 구현을 시작할 때 사용자에게 먼저 상기할 것(2026-12-01 요청): 결제 전 취소 후 지연 승인에 대한 보상 취소 상세 설계는 학습을 위해 보류했다. 정상 결제 흐름을 설명한 뒤, 보상 필요 거래·시도·결과의 영속적 추적, 중복 보상 방지, 외부 결과 불명·서버 중단 후 재조회/복구를 함께 검토한다. 취소된 주문을 완료로 되돌리지 않고 외부 승인을 보상 취소한다는 기존 규칙은 유지한다. 관련 항목은 API_SPEC.md 11절과 BUSINESS_RULES.md 8.3절·DEC-03/DEC-11이며, 이 기록은 상세 설계·구현 완료를 뜻하지 않는다.
- 실제 프로젝트 파일을 읽어 생성된 구조와 버전을 확인한다.
- Git 상태와 브랜치를 확인한다.
- 사용자가 작성한 흐름도와 정책을 검토한다.
- 필수 기능 범위의 ERD와 API 명세를 설계한다.
- 사용자가 선택한 단계부터 구현한다.

## 11. 최근 검증 결과

- 2026-12-04: 오류 코드 추가 후 `.\gradlew.bat test --tests com.example.commercepaymentsystem.common.exception.GlobalExceptionHandlerTest` 실행 결과 BUILD SUCCESSFUL, 테스트 18개 통과(실패·오류·건너뜀 0개). 최초 실행은 Gradle 캐시 접근 권한으로 실패했으며 승인 후 재실행했다. 명세의 고유 오류 코드 60개와 enum 60개의 HTTP 상태 일치·중복 부재 및 diff 형식을 검사했다. 전체 테스트·DB·Security 필터·각 도메인 오류 발생 경로는 이번에 검증하지 않았다.
- 2026-12-03: 성공 응답·다중 필드 검증·정상 본문 테스트 추가 후 `.\gradlew.bat test --tests com.example.commercepaymentsystem.common.exception.GlobalExceptionHandlerTest` 실행 결과 BUILD SUCCESSFUL, 테스트 18개 통과(실패·오류·건너뜀 0개). 최초 실행은 Gradle 캐시 접근 권한으로 실패했으며 승인 후 재실행했다. 전체 테스트·DB·Security 필터·애플리케이션 구동은 이번에 검증하지 않았다.
- 2026-12-03: 필수 본문 누락 처리 추가 후 `.\gradlew.bat test --tests com.example.commercepaymentsystem.common.exception.GlobalExceptionHandlerTest` 실행 결과 BUILD SUCCESSFUL, 테스트 15개 통과(실패·오류·건너뜀 0개). Gradle 캐시 접근 권한 문제는 승인 후 재실행했다. 새 테스트는 본문 자체 누락·선택적 본문 누락·빈 JSON 객체의 필드 누락을 확인하며 기존 12개 테스트도 통과했다. Optional 인자 제외는 구현했지만 별도 요청 테스트는 이번에 추가하지 않았다. 전체 테스트·DB·Security 필터·애플리케이션 구동은 검증하지 않았다.
- 2026-12-03: 정적 리소스 404 테스트 추가 후 `.\gradlew.bat test --tests com.example.commercepaymentsystem.common.exception.GlobalExceptionHandlerTest` 최종 실행 결과 BUILD SUCCESSFUL, 테스트 12개 통과(실패·오류·건너뜀 0개). Gradle 캐시 접근은 권한 승인 후 진행했다. 중간 실행에서 발생한 리소스 위치 설정 오류는 테스트 설정을 수정해 해결했다. 전체 테스트·DB·Security 필터·운영 Boot 리소스 설정·애플리케이션 구동은 이번에 검증하지 않았다.
- 2026-12-03: 필수 헤더 누락 테스트 추가 후 `.\gradlew.bat test --tests com.example.commercepaymentsystem.common.exception.GlobalExceptionHandlerTest` 실행 결과 BUILD SUCCESSFUL, 테스트 11개 통과(실패·오류·건너뜀 0개). 최초 실행은 Gradle 캐시 접근 권한으로 실패했으며 권한 승인 후 재실행했다. 전체 테스트·DB·Security 필터·애플리케이션 구동은 이번에 검증하지 않았다.
- 2026-12-03: 500 응답 테스트 추가 후 `.\gradlew.bat test --tests com.example.commercepaymentsystem.common.exception.GlobalExceptionHandlerTest` 실행 결과 BUILD SUCCESSFUL, 테스트 10개 통과(실패·오류·건너뜀 0개). 최초 실행은 Gradle 캐시 접근 권한으로 실패했으며 권한 승인 후 재실행했다. 전체 테스트·DB·Security 필터·애플리케이션 구동은 이번에 검증하지 않았다.
- 2026-12-03: 404 응답 테스트 추가 후 `.\gradlew.bat test --tests com.example.commercepaymentsystem.common.exception.GlobalExceptionHandlerTest` 실행 결과 BUILD SUCCESSFUL, 테스트 9개 통과(실패·오류·건너뜀 0개). 최초 실행은 Gradle 캐시 접근 권한으로 실패했으며 권한 승인 후 재실행했다. 전체 테스트·DB·Security 필터·애플리케이션 구동은 이번에 검증하지 않았다.
- 2026-12-03: 415 응답 테스트 추가 후 `.\gradlew.bat test --tests com.example.commercepaymentsystem.common.exception.GlobalExceptionHandlerTest` 실행 결과 BUILD SUCCESSFUL, 테스트 8개 통과(실패·오류·건너뜀 0개). 최초 실행은 Gradle 캐시 접근 권한으로 실패했으며 권한 승인 후 재실행했다. 전체 테스트·DB·Security 필터·애플리케이션 구동은 이번에 검증하지 않았다.
- 2026-12-03: 405 응답 테스트 추가 후 `.\gradlew.bat test --tests com.example.commercepaymentsystem.common.exception.GlobalExceptionHandlerTest` 실행 결과 BUILD SUCCESSFUL, 테스트 7개 통과(실패·오류·건너뜀 0개). 최초 실행은 Gradle 캐시 접근 권한으로 실패했으며 권한 승인 후 재실행했다. 전체 테스트·DB·Security 필터·애플리케이션 구동은 이번에 검증하지 않았다.
- 2026-12-03: 타입 변환 실패 테스트 추가 후 `.\gradlew.bat test --tests com.example.commercepaymentsystem.common.exception.GlobalExceptionHandlerTest` 실행 결과 BUILD SUCCESSFUL, 테스트 6개 통과(실패·오류·건너뜀 0개). 최초 실행은 Gradle 캐시 접근 권한으로 실패했으며 권한 승인 후 재실행했다. 전체 테스트·DB·Security 필터·애플리케이션 구동은 이번에 검증하지 않았다.
- 2026-12-03: 필수 쿼리 누락 테스트 추가 후 `.\gradlew.bat test --tests com.example.commercepaymentsystem.common.exception.GlobalExceptionHandlerTest` 실행 결과 BUILD SUCCESSFUL, 테스트 5개 통과(실패·오류·건너뜀 0개). 최초 실행은 Gradle 캐시 접근 권한으로 실패했으며 권한 승인 후 재실행했다. 전체 테스트·DB·Security 필터·애플리케이션 구동은 이번에 검증하지 않았다.
- 2026-12-03: `.\gradlew.bat test --tests com.example.commercepaymentsystem.common.exception.GlobalExceptionHandlerTest` 실행 결과 BUILD SUCCESSFUL, 테스트 4개 통과(실패·오류·건너뜀 0개). 최초 실행은 Gradle 캐시 접근 권한으로 실패했으며 권한 승인 후 재실행했다. 전체 테스트·DB·Security 필터·애플리케이션 구동은 이번에 검증하지 않았다.
- 2026-12-02: @Valid 검증 테스트 추가 후 `.\gradlew.bat test --tests com.example.commercepaymentsystem.common.exception.GlobalExceptionHandlerTest` 실행 결과 BUILD SUCCESSFUL, 테스트 3개 통과(실패·오류·건너뜀 0개). 최초 실행은 Gradle 캐시 접근 권한으로 실패했으며 권한 승인 후 재실행했다. DB·Security 필터·전체 애플리케이션 설정은 검증 범위에 포함하지 않는다.
- 초기 커밋 완료는 사용자 확인을 기준으로 기록했다.
- 2026-12-02: `.\gradlew.bat test --tests com.example.commercepaymentsystem.common.exception.GlobalExceptionHandlerTest` 실행 결과 BUILD SUCCESSFUL, 테스트 2개 통과. 최초 실행은 `C:\.gradle` 캐시 접근 권한으로 실패했으며 권한 승인 후 재실행했다. 전체 테스트·DB 연결·애플리케이션 구동은 이번에 검증하지 않았다. 사용자는 앞서 Git Bash의 `./gradlew compileJava` 성공 결과를 공유했다.

검증을 수행하면 실행한 명령, 결과, 필요한 환경 조건을 이 항목에 갱신한다.

# Commerce Payment System REST API 명세서

작성일: 2026-11-26

문서 개정: 1.2 (2026-12-01) — URL 버전 제거, 공통 계약 채택, 공통 오류 코드 정의 및 중복 환불 응답 동기화

ERD V1의 필수 기능과 ERD V2의 도전 기능을 기반으로 작성했다. URL, DTO 필드명, 공통 응답 필드 구조, 오류 코드·HTTP 상태 및 본문 없는 응답 규칙은 2026-12-01 프로젝트 합의로 채택했다. 입력 길이 등 11절의 나머지 미해결 정책은 별도로 결정한다. 이 문서는 API가 이미 구현·실행되었다는 뜻이 아니다.

## 1. 범위와 API 버전

- V1 범위: 회원·JWT·상품·장바구니·주문·결제·환불·포인트·웹훅 23개 엔드포인트.
- V2 추가 범위: 멤버십·요금제·결제 수단·구독 14개 엔드포인트.
- V2는 V1을 포함하며 전체 37개다. ERD의 V1/V2는 기능 단계이며 URL 버전이 아니다. 2026-12-01 합의에 따라 모든 경로는 버전 구분 없이 /api를 사용한다.
- PortOne V2는 외부 결제 제품 버전이며 우리 URL의 /api과 별개다.
- 로컬 Base URL: http://localhost:8080. 배포 도메인은 미정이며 웹훅 수신에는 HTTPS를 적용한다.
- 상품·요금제 관리자 CRUD, 회원 탈퇴, 포인트 충전·임의 지급, Refresh Token, 공개 스케줄러 실행, 구독 환불 API는 이 범위에 추가하지 않는다.

## 2. REST와 공통 계약

### 2.1 메서드·경로

| 메서드 | 이 명세의 사용 |
|---|---|
| GET | 자원과 계산된 미리보기 조회; 업무 데이터를 변경하지 않음 |
| POST | 회원·주문·환불·구독 생성, 토큰 발급, 결제 확정 요청 처리 |
| PATCH | 기존 자원의 지정 필드만 변경 |
| DELETE | 장바구니 항목 제거, 결제 수단의 서비스상 삭제 |

경로는 소문자 명사와 복수형을 기본으로 한다. cart, checkout-preview, members/me는 현재 회원의 단일 자원을 표현한다. /create, /get, /delete 같은 동사를 붙이지 않는다. 결제 확정은 /payments/{paymentId}/confirmations라는 하위 요청 리소스로 표현한다. 테이블과 API가 반드시 1:1로 대응할 필요는 없다.

### 2.2 요청과 응답 형식

- JSON 필드는 lowerCamelCase, enum 값은 UPPER_SNAKE_CASE다.
- 일반 POST 본문: Content-Type: application/json. PATCH: application/merge-patch+json. PATCH 지원 응답에는 Accept-Patch: application/merge-patch+json을 제공한다.
- PATCH는 명세에 있는 필드만 수정하고, null로 필수값을 지우거나 다른 상태를 직접 지정하면 400이다. 한 요청의 DB 변경은 원자적으로 처리한다.
- GET과 DELETE에는 요청 본문을 보내지 않는다.
- 소비자 API에서 정의하지 않은 입력 필드는 400으로 거부하는 안이다. PortOne 웹훅의 추가 필드·미지원 종류는 별도 호환성 규칙을 따른다.
- 금액은 KRW 정수 원 단위, 포인트도 정수다. 소수 금액은 받지 않는다. ID는 양수 integer(int64)다.
- 시각은 ISO 8601 UTC 예: 2026-11-26T12:00:00Z. 구독 청구일·기간은 KST 날짜 문자열이다.
- 예시 ID·비밀번호·토큰·결제 ID·상점 ID는 모두 설명용 더미 값이다. 실제 결제·서명에 사용할 수 없다. 각 API 예시는 독립된 시점의 예시이며 문서 순서대로 호출한 결과를 뜻하지 않는다.

### 2.3 인증과 소유권

보호 API는 Authorization: Bearer {accessToken}을 사용한다. 인증이 없거나 만료·위조된 토큰이면 401이다. 토큰으로 얻은 회원 ID로 소유권을 확인하며 클라이언트 memberId를 신뢰하지 않는다. 존재하는 타인 자원은 과제 기준에 맞춰 403, 존재하지 않는 자원은 404다.

보호 API와 토큰 응답은 Cache-Control: no-store를 제안한다. 인증 오류는 WWW-Authenticate: Bearer를 포함한다. 로그인 자격 증명 실패와 웹훅 검증 오류는 각각의 계약을 따른다. 비밀번호·토큰·PG 비밀키·빌링키·원본 서명은 로그나 일반 응답에 넣지 않는다.

### 2.4 성공 응답

```json
{
  "success": true,
  "data": {
    "orderId": 1001
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

- 200: 조회·수정·처리 결과 또는 각 API가 허용한 완료 요청의 재전송 결과. 환불 생성의 중복 POST는 7.2절에 따라 409다.
- 201: 신규 자원 생성. 명시된 API는 Location에 식별 URI를 제공한다.
- 204: 응답 본문 없음. 공통 success JSON도 붙이지 않는다.
- 웹훅 200 역시 응답 본문을 비우는 별도 계약이다.

### 2.5 오류 응답

```json
{
  "success": false,
  "error": {
    "code": "INSUFFICIENT_STOCK",
    "message": "주문 가능한 재고가 부족합니다.",
    "details": {
      "productId": 11,
      "requestedQuantity": 2,
      "availableStock": 1
    }
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

| HTTP | 구분 |
|---|---|
| 400 | JSON·필드·ID·페이지·enum 등 입력 오류 |
| 401 | 인증 정보 없음·만료·위조 또는 로그인 실패 |
| 403 | 인증된 회원이 타인 자원에 접근 |
| 404 | 대상 자원 없음 |
| 405 | 지원하지 않는 메서드; Allow 헤더 제공 |
| 409 | 재고·포인트 부족, 상태 전이 불가, 중복 키의 내용 불일치 |
| 415 | 지원하지 않는 Content-Type |
| 500 | 내부 예외; 외부 결제 실패를 의미하지 않음 |
| 502 | 외부 취소 호출 실패 등 upstream 처리 문제 |
| 503 | 외부 조회·처리 일시 불가 또는 결과 확인 필요 |

검증 오류 details는 violations: [{field, reason}] 형태를 제안한다. 비밀번호 등 입력 원문은 포함하지 않는다. 영속화 이후 오류가 발생하면 error.details에 paymentId/refundId/subscriptionId 같은 확인용 식별자와 상태 조회 URI를 넣는다. 무조건 새 거래를 생성해 재시도하지 않는다.

#### 공통 오류 코드 (2026-12-01 확정)

아래는 여러 API가 공유하는 오류 이름과 HTTP 상태다. 개별 API가 더 구체적인 코드를 정의한 경우 해당 코드를 우선한다. 응답의 code는 아래 이름을 사용하며 message는 사용자용 설명이다. 내부 예외 원문을 message로 전달하지 않는다.

| HTTP | 코드 | 조건 |
|---|---|---|
| 400 | INVALID_REQUEST | 정의되지 않은 입력 필드·중복 선택 ID 등 요청 규칙 위반; 아래 세부 코드나 개별 업무 코드로 분류되지 않는 경우 |
| 400 | INVALID_INPUT_VALUE | 필드 형식·범위 검증 실패 또는 경로·쿼리 값의 타입/enum 변환 실패. 잘못된 정렬 값은 INVALID_SORT, 가격 범위는 INVALID_PRICE_RANGE 등 개별 코드를 우선 |
| 400 | INVALID_REQUEST_BODY | JSON 문법 오류, JSON 본문 필드 타입 불일치, 읽을 수 없는 본문 |
| 400 | MISSING_REQUEST_VALUE | 필수 쿼리·헤더 또는 필수 요청 본문 자체 누락. DTO 필드 누락에 따른 검증 실패는 INVALID_INPUT_VALUE; 환불 키 누락·형식 오류는 IDEMPOTENCY_KEY_REQUIRED |
| 401 | AUTHENTICATION_REQUIRED | 보호 API의 인증 정보 없음 |
| 401 | INVALID_TOKEN | 토큰 형식·서명 등 검증 실패; 만료만 확인된 경우는 TOKEN_EXPIRED |
| 401 | TOKEN_EXPIRED | 검증된 토큰의 유효기간 만료 |
| 401 | INVALID_CREDENTIALS | 로그인 이메일 또는 비밀번호 불일치; 계정 존재 여부를 구분하지 않음 |
| 403 | RESOURCE_FORBIDDEN | 인증된 회원이 존재하는 타인 소유 자원에 접근 |
| 404 | URL_NOT_FOUND | 등록된 API 경로가 없음. 대상 자원이 없는 경우에는 PRODUCT_NOT_FOUND 등 개별 코드를 사용 |
| 405 | METHOD_NOT_ALLOWED | 경로는 있으나 지원하지 않는 HTTP 메서드; Allow 헤더 제공 |
| 409 | CONCURRENT_UPDATE_CONFLICT | 동시 변경 충돌이 확인되어 현재 작업을 완료하지 못함. 자동 재시도나 외부 결제 미실행을 보장하지 않으며 결과 불명·PG 오류 코드를 대체하지 않음 |
| 415 | UNSUPPORTED_MEDIA_TYPE | 지원하지 않는 Content-Type |
| 500 | INTERNAL_SERVER_ERROR | 별도 계약으로 분류하지 못한 내부 예외; SQL·스택 트레이스 등 원문 비공개 |

401 인증 응답은 WWW-Authenticate: Bearer를 포함한다. 토큰 인증·인가의 필터 오류는 Security 경계에서 같은 실패 응답 필드 구조를 사용한다. 이 표는 외부 응답 계약이며 Java 예외 클래스별 매핑과 실제 처리는 구현·검증이 필요하다. 오류 코드를 정의했다는 이유만으로 모든 오류가 BusinessException으로 발생하는 것은 아니다.

### 2.6 목록과 페이지

2026-12-01 프로젝트 합의로 아래 페이지 정책을 채택했다. 실제 API 구현·검증 완료를 의미하지 않는다.

- page 기본 1, size 기본 20, 최대 100. page=0과 음수, size=0 또는 100 초과는 400이다.
- Spring Pageable의 0 기반 인덱스는 서버 내부에서 page - 1로 변환한다. 외부 응답은 1 기반을 유지한다.
- 결과가 없거나 범위를 넘는 페이지는 200이며 items=[]다. totalElements는 전체 필터 결과 수를 유지한다. 실제 결과가 0일 때만 totalPages=0이다.
- 정렬 동률은 id를 추가 기준으로 사용해 순서를 고정한다. 페이징은 동시 변경 중의 완전한 스냅샷을 보장하지 않는다.

```json
{
  "success": true,
  "data": {
    "items": [],
    "page": 1,
    "size": 20,
    "totalElements": 0,
    "totalPages": 0,
    "hasNext": false
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

## 3. API 목록

### V1 필수

| ID | 영역 | 메서드 | 경로 | 기능 | 인증 | 정상 HTTP |
|---|---|---|---|---|---|---|
| [MEM-01](#mem-01) | 회원·인증 | POST | /api/members | 회원가입 | 공개 | 201 |
| [AUTH-01](#auth-01) | 회원·인증 | POST | /api/auth/tokens | 로그인 및 Access Token 발급 | 공개 | 200 |
| [MEM-02](#mem-02) | 회원·인증 | GET | /api/members/me | 내 정보 조회 | JWT | 200 |
| [PROD-01](#prod-01) | 상품 | GET | /api/products | 상품 목록 조회 | 공개 | 200 |
| [PROD-02](#prod-02) | 상품 | GET | /api/products/{productId} | 상품 상세 조회 | 공개 | 200 |
| [CART-01](#cart-01) | 장바구니 | GET | /api/cart | 내 장바구니 조회 | JWT | 200 |
| [CART-02](#cart-02) | 장바구니 | POST | /api/cart/items | 장바구니 상품 담기 | JWT | 201 / 200 |
| [CART-03](#cart-03) | 장바구니 | PATCH | /api/cart/items/{cartItemId} | 장바구니 상품 수량 변경 | JWT | 200 |
| [CART-04](#cart-04) | 장바구니 | DELETE | /api/cart/items/{cartItemId} | 장바구니 상품 삭제 | JWT | 204 |
| [CART-05](#cart-05) | 장바구니 | DELETE | /api/cart/items | 장바구니 전체 비우기 | JWT | 204 |
| [ORD-01](#ord-01) | 주문 | GET | /api/checkout-preview | 주문서 미리보기 | JWT | 200 |
| [ORD-02](#ord-02) | 주문 | POST | /api/orders | 주문 및 결제 대기 레코드 생성 | JWT | 201 |
| [ORD-03](#ord-03) | 주문 | GET | /api/orders | 내 주문 목록 조회 | JWT | 200 |
| [ORD-04](#ord-04) | 주문 | GET | /api/orders/{orderId} | 주문 상세 조회 | JWT | 200 |
| [ORD-05](#ord-05) | 주문 | PATCH | /api/orders/{orderId} | 결제 전 주문 취소 | JWT | 200 |
| [PAY-01](#pay-01) | 결제 | GET | /api/payments/{paymentId} | 결제 상태 조회 | JWT | 200 |
| [PAY-02](#pay-02) | 결제 | POST | /api/payments/{paymentId}/confirmations | 결제 확정 요청 | JWT | 200 |
| [REF-01](#ref-01) | 환불 | POST | /api/payments/{paymentId}/refunds | 부분 또는 전액 환불 생성 | JWT | 201 |
| [REF-02](#ref-02) | 환불 | GET | /api/payments/{paymentId}/refunds | 결제별 환불 목록 조회 | JWT | 200 |
| [REF-03](#ref-03) | 환불 | GET | /api/refunds/{refundId} | 환불 상세 조회 | JWT | 200 |
| [POINT-01](#point-01) | 포인트 | GET | /api/members/me/points | 내 포인트 잔액 조회 | JWT | 200 |
| [POINT-02](#point-02) | 포인트 | GET | /api/members/me/point-transactions | 내 포인트 원장 조회 | JWT | 200 |
| [WEB-01](#web-01) | 웹훅 | POST | /api/webhooks/portone | PortOne 웹훅 수신 | 서명 | 200 |

### V2 추가

| ID | 영역 | 메서드 | 경로 | 기능 | 인증 | 정상 HTTP |
|---|---|---|---|---|---|---|
| [GRADE-01](#grade-01) | 멤버십 | GET | /api/membership-grades | 멤버십 등급 정책 조회 | 공개 | 200 |
| [GRADE-02](#grade-02) | 멤버십 | GET | /api/members/me/membership | 내 멤버십 조회 | JWT | 200 |
| [PLAN-01](#plan-01) | 구독 요금제 | GET | /api/subscription-plans | 구독 요금제 목록 조회 | 공개 | 200 |
| [PLAN-02](#plan-02) | 구독 요금제 | GET | /api/subscription-plans/{planId} | 구독 요금제 상세 조회 | 공개 | 200 |
| [METHOD-01](#method-01) | 구독 결제 수단 | POST | /api/payment-methods | 발급된 빌링키 등록 | JWT | 201 / 200 |
| [METHOD-02](#method-02) | 구독 결제 수단 | GET | /api/payment-methods | 내 결제 수단 목록 조회 | JWT | 200 |
| [METHOD-03](#method-03) | 구독 결제 수단 | GET | /api/payment-methods/{paymentMethodId} | 결제 수단 상세 조회 | JWT | 200 |
| [METHOD-04](#method-04) | 구독 결제 수단 | PATCH | /api/payment-methods/{paymentMethodId} | 기본 결제 수단 설정 | JWT | 200 |
| [METHOD-05](#method-05) | 구독 결제 수단 | DELETE | /api/payment-methods/{paymentMethodId} | 결제 수단 삭제 | JWT | 204 |
| [SUB-01](#sub-01) | 구독 | POST | /api/subscriptions | 구독 시작 및 첫 결제 | JWT | 201 |
| [SUB-02](#sub-02) | 구독 | GET | /api/subscriptions | 내 구독 목록 조회 | JWT | 200 |
| [SUB-03](#sub-03) | 구독 | GET | /api/subscriptions/{subscriptionId} | 구독 상세 조회 | JWT | 200 |
| [SUB-04](#sub-04) | 구독 | PATCH | /api/subscriptions/{subscriptionId} | 구독 해지 | JWT | 200 |
| [SUB-05](#sub-05) | 구독 | GET | /api/subscriptions/{subscriptionId}/invoices | 구독 청구서 목록 조회 | JWT | 200 |

## 4. 엔드포인트 상세

<a id="mem-01"></a>

### MEM-01 회원가입 (V1)

```http
POST /api/members
Content-Type: application/json
```

인증: 불필요

요청 본문:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| email | string | 예 | 이메일 형식, 최대 255자; trim 후 소문자 정규화 제안 |
| password | string | 예 | 8~64자; BCrypt 사용 시 UTF-8 72바이트 이하 검증 (2026-12-01 확정) |
| name | string | 예 | 공백 제외 이름, 최대 50자 |
| phoneNumber | string | 예 | 국내 휴대폰 번호, 010-으로 시작하고 뒤에 숫자 4자리씩 하이픈으로 구분한 형식(예: 010-1234-5678), 최대 20자 (2026-12-01 확정). 하이픈 없는 입력은 400 INVALID_INPUT_VALUE |

```json
{
  "email": "learner@example.com",
  "password": "StudyPay!2026",
  "name": "학습회원",
  "phoneNumber": "010-1234-5678"
}
```

정상 응답: **201 Created**, 응답 모델: **Member**

```http
Location: /api/members/me
```

```json
{
  "success": true,
  "data": {
    "memberId": 1,
    "email": "learner@example.com",
    "name": "학습회원",
    "phoneNumber": "010-1234-5678",
    "pointBalance": 0,
    "createdAt": "2026-11-26T12:00:00Z"
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 회원과 장바구니를 같은 DB 트랜잭션에서 생성한다. V2에서는 기본 NORMAL 멤버십도 함께 생성한다.
- 비밀번호는 PasswordEncoder로 단방향 해시하여 저장하고 응답·로그에 남기지 않는다.
- Location은 본인 자원 조회 URI다. 접근하려면 이후 로그인으로 얻은 토큰이 필요하다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 409 | EMAIL_ALREADY_EXISTS | 정규화된 이메일 중복 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="auth-01"></a>

### AUTH-01 로그인 및 Access Token 발급 (V1)

```http
POST /api/auth/tokens
Content-Type: application/json
```

인증: 불필요

요청 본문:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| email | string | 예 | 회원가입과 같은 이메일 정규화 |
| password | string | 예 | 가입 시 비밀번호 |

```json
{
  "email": "learner@example.com",
  "password": "StudyPay!2026"
}
```

정상 응답: **200 OK**, 응답 모델: **Token**

```http
Cache-Control: no-store
```

```json
{
  "success": true,
  "data": {
    "accessToken": "REPLACE_WITH_REAL_ACCESS_TOKEN",
    "tokenType": "Bearer",
    "expiresIn": 3600
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 이메일 존재 여부를 구분하지 않는 동일한 오류 메시지를 사용한다.
- Access Token 유효기간은 3600초(1시간)로 확정했다 (2026-12-01). 만료 후 보호 API 요청은 401 TOKEN_EXPIRED이며 다시 로그인해 토큰을 발급받는다. Refresh Token·로그아웃·블랙리스트는 현재 범위에 추가하지 않는다. Refresh Token 도입 시 Access Token 유효기간 단축 여부와 갱신·폐기 정책을 함께 재검토한다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 401 | INVALID_CREDENTIALS | 이메일 또는 비밀번호 불일치 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="mem-02"></a>

### MEM-02 내 정보 조회 (V1)

```http
GET /api/members/me
Authorization: Bearer {accessToken}
```

인증: Bearer JWT

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **Member**

```json
{
  "success": true,
  "data": {
    "memberId": 1,
    "email": "learner@example.com",
    "name": "학습회원",
    "phoneNumber": "010-1234-5678",
    "pointBalance": 40200,
    "createdAt": "2026-11-26T12:00:00Z"
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 회원 식별자는 JWT에서 얻는다. 회원 ID를 쿼리나 본문으로 받지 않는다.

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="prod-01"></a>

### PROD-01 상품 목록 조회 (V1)

```http
GET /api/products?category=LIVING&minPrice=10000&maxPrice=30000&saleStatus=ON_SALE&outOfStock=false&sort=PRICE_ASC&page=1&size=20
```

인증: 불필요

쿼리 파라미터:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| category | string | 아니오 | LIVING(생활용품), FOOD(식품), FASHION(패션), ELECTRONICS(전자제품); 미입력 시 전체 (2026-12-01 확정) |
| minPrice | integer(int64) | 아니오 | 0 이상 최소 가격 |
| maxPrice | integer(int64) | 아니오 | 0 이상 최대 가격, minPrice 이상 |
| saleStatus | enum | 아니오 | ON_SALE 또는 DISCONTINUED; 미입력 시 둘 다 |
| outOfStock | boolean | 아니오 | true: 재고 0, false: 재고 양수, 미입력: 둘 다 |
| sort | enum | 아니오 | LATEST(기본), PRICE_ASC, PRICE_DESC |
| page | integer | 아니오 | 1 이상, 기본 1 |
| size | integer | 아니오 | 1~100, 기본 20 |

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **Page<ProductSummary>**

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "productId": 11,
        "name": "머그컵",
        "price": 15000,
        "stock": 10,
        "category": "LIVING",
        "saleStatus": "ON_SALE",
        "outOfStock": false,
        "createdAt": "2026-11-26T12:00:00Z"
      }
    ],
    "page": 1,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1,
    "hasNext": false
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- LATEST는 createdAt DESC, id DESC; PRICE_ASC는 price ASC, id ASC; PRICE_DESC는 price DESC, id DESC를 제안한다.
- 필터 미지정 시 단종·품절 상품도 조회한다. 상품 탐색 화면은 필요한 필터를 명시한다.
- 품절은 stock = 0으로 계산하며 별도의 품절 상태 컬럼을 요구하지 않는다.
- 상품 등록·수정·삭제 API는 과제 범위 밖이다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 400 | INVALID_PRICE_RANGE | minPrice > maxPrice |
| 400 | INVALID_SORT | 허용되지 않은 정렬 값 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="prod-02"></a>

### PROD-02 상품 상세 조회 (V1)

```http
GET /api/products/{productId}
```

인증: 불필요

경로 변수:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| productId | integer(int64) | 예 | 양수 상품 ID; 존재 여부 확인 |

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **ProductDetail**

```json
{
  "success": true,
  "data": {
    "productId": 11,
    "name": "머그컵",
    "price": 15000,
    "stock": 10,
    "category": "LIVING",
    "saleStatus": "ON_SALE",
    "outOfStock": false,
    "createdAt": "2026-11-26T12:00:00Z",
    "description": "일상에서 사용하는 머그컵",
    "updatedAt": "2026-11-26T12:00:00Z"
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 단종·품절이어도 상세 조회는 허용한다. 주문 가능 여부는 주문 단계에서 다시 검증한다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 404 | PRODUCT_NOT_FOUND | 상품 없음 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="cart-01"></a>

### CART-01 내 장바구니 조회 (V1)

```http
GET /api/cart
Authorization: Bearer {accessToken}
```

인증: Bearer JWT

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **Cart**

```json
{
  "success": true,
  "data": {
    "cartId": 1,
    "items": [
      {
        "cartItemId": 101,
        "productId": 11,
        "productName": "머그컵",
        "unitPrice": 15000,
        "quantity": 2,
        "lineAmount": 30000,
        "stock": 10,
        "saleStatus": "ON_SALE",
        "orderable": true
      }
    ],
    "totalAmount": 30000
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 현재 상품 가격을 기준으로 합계를 계산한다. 장바구니는 주문 가격을 확정하지 않는다.
- 빈 장바구니는 items: [], totalAmount: 0으로 200을 반환한다.
- 기존 항목이 품절·단종되었더라도 조회에 포함하고 orderable로 표시한다.

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="cart-02"></a>

### CART-02 장바구니 상품 담기 (V1)

```http
POST /api/cart/items
Authorization: Bearer {accessToken}
Content-Type: application/json
```

인증: Bearer JWT

요청 본문:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| productId | integer(int64) | 예 | 존재하는 상품 ID |
| quantity | integer | 예 | 추가할 수량, 1 이상 |

```json
{
  "productId": 11,
  "quantity": 2
}
```

정상 응답: **201 Created**, 응답 모델: **CartItem**

```json
{
  "success": true,
  "data": {
    "cartItemId": 101,
    "productId": 11,
    "productName": "머그컵",
    "unitPrice": 15000,
    "quantity": 2,
    "lineAmount": 30000,
    "stock": 10,
    "saleStatus": "ON_SALE",
    "orderable": true
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

다른 정상 결과:

- 같은 상품이 이미 있으면 수량을 합산하고 200 OK로 기존 항목을 반환한다.

처리 규칙:

- 기존 수량 + 요청 수량으로 재고를 검증한다. 장바구니 담기는 재고를 예약하거나 차감하지 않는다.
- UNIQUE(cart_id, product_id) 및 적절한 동시 처리로 중복 행을 방지한다.
- POST 재전송은 수량을 다시 증가시킬 수 있다. 이 API에는 환불용 Idempotency-Key를 적용하지 않는다.
- 응답은 CartItem이며 단건 GET API는 현재 제공하지 않는다. 생성 응답의 Location은 생략한다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 404 | PRODUCT_NOT_FOUND | 상품 없음 |
| 409 | PRODUCT_NOT_ON_SALE | 단종 상품 |
| 409 | INSUFFICIENT_STOCK | 합산 수량이 현재 재고를 초과 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="cart-03"></a>

### CART-03 장바구니 상품 수량 변경 (V1)

```http
PATCH /api/cart/items/{cartItemId}
Authorization: Bearer {accessToken}
Content-Type: application/merge-patch+json
```

인증: Bearer JWT

경로 변수:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| cartItemId | integer(int64) | 예 | 양수 자원 ID; 소유권 확인 |

요청 본문:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| quantity | integer | 예 | 변경 후 최종 수량, 1 이상 |

```json
{
  "quantity": 3
}
```

정상 응답: **200 OK**, 응답 모델: **CartItem**

```json
{
  "success": true,
  "data": {
    "cartItemId": 101,
    "productId": 11,
    "productName": "머그컵",
    "unitPrice": 15000,
    "quantity": 3,
    "lineAmount": 45000,
    "stock": 10,
    "saleStatus": "ON_SALE",
    "orderable": true
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- quantity는 증가량이 아니라 최종 수량이다. 0으로 변경하지 않고 삭제 API를 사용한다.
- 변경하는 항목의 소유권을 JWT 회원 기준으로 검증한다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 404 | CART_ITEM_NOT_FOUND | 항목 없음 |
| 403 | RESOURCE_FORBIDDEN | 타인 장바구니 항목 |
| 409 | INSUFFICIENT_STOCK | 변경 수량이 재고 초과 |
| 409 | PRODUCT_NOT_ON_SALE | 단종 상품 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="cart-04"></a>

### CART-04 장바구니 상품 삭제 (V1)

```http
DELETE /api/cart/items/{cartItemId}
Authorization: Bearer {accessToken}
```

인증: Bearer JWT

경로 변수:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| cartItemId | integer(int64) | 예 | 양수 자원 ID; 소유권 확인 |

요청 본문:

없음.

정상 응답: **204 No Content**, 응답 모델: **없음**

응답 본문 없음.

처리 규칙:

- 이미 없는 항목은 204로 응답하는 안이다.
- 장바구니 항목만 삭제하며 상품·주문·재고는 변경하지 않는다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 403 | RESOURCE_FORBIDDEN | 존재하는 타인 항목 삭제 시도 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="cart-05"></a>

### CART-05 장바구니 전체 비우기 (V1)

```http
DELETE /api/cart/items
Authorization: Bearer {accessToken}
```

인증: Bearer JWT

요청 본문:

없음.

정상 응답: **204 No Content**, 응답 모델: **없음**

응답 본문 없음.

처리 규칙:

- 회원의 장바구니 항목만 모두 삭제한다. carts 행은 유지한다.
- 빈 상태에서 다시 요청해도 204다.

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="ord-01"></a>

### ORD-01 주문서 미리보기 (V1)

```http
GET /api/checkout-preview?cartItemIds=101
Authorization: Bearer {accessToken}
```

인증: Bearer JWT

쿼리 파라미터:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| cartItemIds | integer[] | 아니오 | 쉼표 구분 항목 ID; 생략 또는 빈 값이면 장바구니 전체 |

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **CheckoutPreview**

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "cartItemId": 101,
        "productId": 11,
        "productName": "머그컵",
        "unitPrice": 15000,
        "quantity": 2,
        "lineAmount": 30000,
        "stock": 10,
        "saleStatus": "ON_SALE",
        "orderable": true
      }
    ],
    "totalAmount": 30000,
    "availablePoints": 50000,
    "allItemsOrderable": true
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- GET 읽기 전용이다. 주문·결제 생성, 재고 차감, 포인트 사용을 하지 않는다.
- 현재 가격·재고와 회원 잔액을 보여준다. orderable은 미리보기 시점의 참고값이며 주문 생성에서 재검증한다.
- 중복 ID를 전달하면 400을 반환한다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 403 | RESOURCE_FORBIDDEN | 선택 항목이 타인 소유 |
| 404 | CART_ITEM_NOT_FOUND | 선택 항목 없음 |
| 409 | CART_EMPTY | 선택할 장바구니 항목 없음 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="ord-02"></a>

### ORD-02 주문 및 결제 대기 레코드 생성 (V1)

```http
POST /api/orders
Authorization: Bearer {accessToken}
Content-Type: application/json
```

인증: Bearer JWT

요청 본문:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| cartItemIds | integer[] | 아니오 | 생략 또는 []이면 전체; 값이 있으면 선택 항목 |
| usedPoints | integer(int64) | 예 | 0 이상이며 총액 이하; 실제 사용 시 잔액 이내 |

```json
{
  "cartItemIds": [
    101
  ],
  "usedPoints": 10000
}
```

정상 응답: **201 Created**, 응답 모델: **OrderDetail**

```http
Location: /api/orders/1001
```

```json
{
  "success": true,
  "data": {
    "orderId": 1001,
    "orderNo": "ORD-20261126-EXAMPLE001",
    "status": "PENDING_PAYMENT",
    "totalAmount": 30000,
    "usedPoints": 10000,
    "items": [
      {
        "orderItemId": 2001,
        "productId": 11,
        "productName": "머그컵",
        "unitPrice": 15000,
        "quantity": 2,
        "lineAmount": 30000,
        "refundedQuantity": 0,
        "refundableQuantity": 0
      }
    ],
    "payment": {
      "paymentId": 501,
      "orderId": 1001,
      "portonePaymentId": "pay-11111111-1111-4111-8111-111111111111",
      "orderAmount": 30000,
      "pointAmount": 10000,
      "pgAmount": 20000,
      "earnedPoints": 0,
      "status": "PENDING",
      "paidAt": null,
      "createdAt": "2026-11-26T12:00:00Z",
      "updatedAt": "2026-11-26T12:00:00Z"
    },
    "createdAt": "2026-11-26T12:00:00Z",
    "updatedAt": "2026-11-26T12:00:00Z"
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 서버가 상품 현재가로 총액을 계산한다. 회원 ID, 상품 가격, 주문 총액, PG 금액은 클라이언트 입력을 받지 않는다.
- 단일 TX에서 재고 검증·선차감, 주문·주문 상품 스냅샷, 결제 대기 레코드를 함께 저장한다. 하나라도 실패하면 전체 롤백한다.
- paymentId는 내부 DB PK, portonePaymentId는 서버가 채번한 외부 결제 식별자다. 서로 다른 값이다.
- 포인트는 이 단계에서 실제 차감하지 않는다. usedPoints=0이면 음수 포인트 잔액이어도 PG 결제를 진행할 수 있다.
- 장바구니는 유지한다. 응답의 payment.pgAmount를 결제창에 사용한다.
- 결제 대기 상태의 refundableQuantity는 0이다. 아직 환불되지 않은 수량과 실제 환불 가능 수량을 구분한다.
- 이 POST의 임의 재전송은 별도 주문을 생성할 수 있다. 자동 재시도·이중 클릭 방지와 주문 생성 멱등 키 도입은 후속 설계다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 403 | RESOURCE_FORBIDDEN | 타인 장바구니 항목 |
| 404 | CART_ITEM_NOT_FOUND | 항목 없음 |
| 409 | CART_EMPTY | 주문할 항목 없음 |
| 409 | PRODUCT_NOT_ON_SALE | 단종 상품 |
| 409 | INSUFFICIENT_STOCK | 재고 부족 |
| 409 | INSUFFICIENT_POINTS | 사용할 포인트 부족 |
| 400 | INVALID_POINT_AMOUNT | 음수 또는 주문 총액 초과 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="ord-03"></a>

### ORD-03 내 주문 목록 조회 (V1)

```http
GET /api/orders
Authorization: Bearer {accessToken}
```

인증: Bearer JWT

쿼리 파라미터:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| status | enum | 아니오 | PENDING_PAYMENT, COMPLETED, CANCELLED |
| page | integer | 아니오 | 1 이상, 기본 1 |
| size | integer | 아니오 | 1~100, 기본 20 |

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **Page<OrderSummary>**

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "orderId": 1001,
        "orderNo": "ORD-20261126-EXAMPLE001",
        "status": "COMPLETED",
        "totalAmount": 30000,
        "usedPoints": 10000,
        "itemCount": 1,
        "totalQuantity": 2,
        "createdAt": "2026-11-26T12:00:00Z"
      }
    ],
    "page": 1,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1,
    "hasNext": false
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 본인 주문만 최신순(createdAt DESC, id DESC)으로 반환한다.
- 결과 없음은 빈 페이지와 200이다.

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="ord-04"></a>

### ORD-04 주문 상세 조회 (V1)

```http
GET /api/orders/{orderId}
Authorization: Bearer {accessToken}
```

인증: Bearer JWT

경로 변수:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| orderId | integer(int64) | 예 | 양수 자원 ID; 소유권 확인 |

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **OrderDetail**

```json
{
  "success": true,
  "data": {
    "orderId": 1001,
    "orderNo": "ORD-20261126-EXAMPLE001",
    "status": "COMPLETED",
    "totalAmount": 30000,
    "usedPoints": 10000,
    "items": [
      {
        "orderItemId": 2001,
        "productId": 11,
        "productName": "머그컵",
        "unitPrice": 15000,
        "quantity": 2,
        "lineAmount": 30000,
        "refundedQuantity": 0,
        "refundableQuantity": 2
      }
    ],
    "payment": {
      "paymentId": 501,
      "orderId": 1001,
      "portonePaymentId": "pay-11111111-1111-4111-8111-111111111111",
      "orderAmount": 30000,
      "pointAmount": 10000,
      "pgAmount": 20000,
      "earnedPoints": 200,
      "status": "PAID",
      "paidAt": "2026-11-26T12:00:00Z",
      "createdAt": "2026-11-26T12:00:00Z",
      "updatedAt": "2026-11-26T12:00:00Z"
    },
    "createdAt": "2026-11-26T12:00:00Z",
    "updatedAt": "2026-11-26T12:00:00Z"
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 상품명·가격은 주문 상품 스냅샷을 사용한다.
- 결제 상태, 사용·적립 포인트 및 상품별 누적 환불 수량을 함께 반환한다.
- refundableQuantity는 결제가 PAID 또는 PARTIALLY_REFUNDED이면 quantity − refundedQuantity, 나머지 상태이면 0이다. 조회 시점의 값이며 환불 실행 시 상태와 수량을 다시 검증한다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 404 | ORDER_NOT_FOUND | 주문 없음 |
| 403 | RESOURCE_FORBIDDEN | 타인 주문 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="ord-05"></a>

### ORD-05 결제 전 주문 취소 (V1)

```http
PATCH /api/orders/{orderId}
Authorization: Bearer {accessToken}
Content-Type: application/merge-patch+json
```

인증: Bearer JWT

경로 변수:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| orderId | integer(int64) | 예 | 양수 자원 ID; 소유권 확인 |

요청 본문:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| status | enum | 예 | CANCELLED만 허용 |

```json
{
  "status": "CANCELLED"
}
```

정상 응답: **200 OK**, 응답 모델: **OrderDetail**

```json
{
  "success": true,
  "data": {
    "orderId": 1001,
    "orderNo": "ORD-20261126-EXAMPLE001",
    "status": "CANCELLED",
    "totalAmount": 30000,
    "usedPoints": 10000,
    "items": [
      {
        "orderItemId": 2001,
        "productId": 11,
        "productName": "머그컵",
        "unitPrice": 15000,
        "quantity": 2,
        "lineAmount": 30000,
        "refundedQuantity": 0,
        "refundableQuantity": 0
      }
    ],
    "payment": {
      "paymentId": 501,
      "orderId": 1001,
      "portonePaymentId": "pay-11111111-1111-4111-8111-111111111111",
      "orderAmount": 30000,
      "pointAmount": 10000,
      "pgAmount": 20000,
      "earnedPoints": 0,
      "status": "FAILED",
      "paidAt": null,
      "createdAt": "2026-11-26T12:00:00Z",
      "updatedAt": "2026-11-26T12:00:00Z"
    },
    "createdAt": "2026-11-26T12:00:00Z",
    "updatedAt": "2026-11-26T12:00:00Z"
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 허용 전이는 PENDING_PAYMENT → CANCELLED뿐이다. 클라이언트가 COMPLETED를 직접 지정할 수 없다.
- 한 TX에서 주문취소·결제실패·선차감 재고 복구를 처리한다. 장바구니와 포인트 잔액은 유지한다.
- 이미 CANCELLED이면 재고를 다시 복구하지 않고 200으로 현재 주문을 반환한다.
- 결제 전 취소로 주문 CANCELLED + 결제 FAILED가 되었어도 외부 승인 확인과 보상 취소를 생략하지 않는다. PAY-02의 「취소 후 지연 승인 처리 우선순위」를 웹훅과 함께 적용한다.
- 이미 취소된 주문의 결제 확정은 허용하지 않는다. 취소 후 승인 잔액이 확인되면 TX 밖에서 보상 취소하고, 주문·결제는 CANCELLED / FAILED를 유지한다. 이미 복구한 재고와 변경하지 않은 포인트를 다시 반영하지 않는다.
- 전액 환불로 CANCELLED + REFUNDED가 된 건은 지연 승인 보상 대상이 아니다. 기존 환불 상태를 반환하며 이중 취소하지 않는다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 404 | ORDER_NOT_FOUND | 주문 없음 |
| 403 | RESOURCE_FORBIDDEN | 타인 주문 |
| 409 | ORDER_ALREADY_PAID | 결제 완료 주문은 환불 API 사용 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="pay-01"></a>

### PAY-01 결제 상태 조회 (V1)

```http
GET /api/payments/{paymentId}
Authorization: Bearer {accessToken}
```

인증: Bearer JWT

경로 변수:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| paymentId | integer(int64) | 예 | 양수 자원 ID; 소유권 확인 |

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **Payment**

```json
{
  "success": true,
  "data": {
    "paymentId": 501,
    "orderId": 1001,
    "portonePaymentId": "pay-11111111-1111-4111-8111-111111111111",
    "orderAmount": 30000,
    "pointAmount": 10000,
    "pgAmount": 20000,
    "earnedPoints": 200,
    "status": "PAID",
    "paidAt": "2026-11-26T12:00:00Z",
    "createdAt": "2026-11-26T12:00:00Z",
    "updatedAt": "2026-11-26T12:00:00Z"
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 우리 DB의 결제 상태를 반환한다. GET 자체가 포인트 적립이나 상태 전이를 일으키지 않는다.
- 외부 상태 재확인이 필요하면 같은 결제 확정 요청을 재시도하거나 웹훅·복구 처리를 기다린다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 404 | PAYMENT_NOT_FOUND | 결제 없음 |
| 403 | RESOURCE_FORBIDDEN | 타인 결제 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="pay-02"></a>

### PAY-02 결제 확정 요청 (V1)

```http
POST /api/payments/{paymentId}/confirmations
Authorization: Bearer {accessToken}
Content-Type: application/json
```

인증: Bearer JWT

경로 변수:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| paymentId | integer(int64) | 예 | 양수 자원 ID; 소유권 확인 |

요청 본문:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| portonePaymentId | string | 예 | 주문 생성 응답에 포함된 외부 결제 ID |

```json
{
  "portonePaymentId": "pay-11111111-1111-4111-8111-111111111111"
}
```

정상 응답: **200 OK**, 응답 모델: **Payment**

```json
{
  "success": true,
  "data": {
    "paymentId": 501,
    "orderId": 1001,
    "portonePaymentId": "pay-11111111-1111-4111-8111-111111111111",
    "orderAmount": 30000,
    "pointAmount": 10000,
    "pgAmount": 20000,
    "earnedPoints": 200,
    "status": "PAID",
    "paidAt": "2026-11-26T12:00:00Z",
    "createdAt": "2026-11-26T12:00:00Z",
    "updatedAt": "2026-11-26T12:00:00Z"
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 결제 확정 요청을 하위 리소스로 표현했다. 별도 confirmations 테이블을 반드시 만들라는 뜻은 아니다.
- 소유권과 저장된 portonePaymentId를 먼저 검증한 뒤 서버가 해당 PortOne 결제 정보를 조회한다. 잘못 전달된 타 결제를 임의로 취소하지 않는다.
- PG 승인 상태·실제 금액·중복 처리 여부를 확인한다. TX 안에서 결제·회원 잠금 후 상태와 포인트 잔액을 재검증한다.
- 주문완료, 결제완료, 포인트 사용·적립·잔액, 적립 스냅샷, 주문 대상 장바구니 항목 정리를 같은 TX에서 처리한다. 재고는 다시 차감하지 않는다.
- PG 금액 0원은 결제창과 PortOne 조회 없이 같은 확정 로직으로 처리한다. 적립은 0이다.
- 이미 PAID / PARTIALLY_REFUNDED / REFUNDED이면 추가 반영 없이 현재 결제 상태를 200으로 반환한다. 전액 환불에 따른 주문 CANCELLED + 결제 REFUNDED도 여기에 포함한다.
- 결제 전 취소로 CANCELLED + FAILED가 된 건은 아래 지연 승인 처리 규칙이 일반 FAILED 거부보다 우선한다. 내부 FAILED만으로 외부 승인 여부까지 확정하지 않는다.
- 취소 후 지연 승인 처리 대상이 아닌 확정 실패 건은 필요한 외부 정합성 확인·보상 절차를 거친 뒤 409 PAYMENT_FAILED다.
- 외부 조회 실패만으로 FAILED나 주문취소로 단정하지 않는다. 503 응답 뒤 같은 paymentId·portonePaymentId로 재시도할 수 있다.
- PG 승인 후 내부 반영 실패 시 외부 호출은 TX 밖에서 보상 취소하고, 취소 확인 후 상태·재고를 정리한다. 이미 취소된 주문의 재고 복구·포인트 처리를 중복 실행하지 않는다. 보상 취소 미확인 건은 별도로 기록한다.
- 서버 내부 예외는 500이며, 응답에는 paymentId와 결과 확인 URI를 포함할 수 있다. 500만 보고 PG 실패라고 단정하지 않는다.

#### 취소 후 지연 승인 처리 우선순위

이 규칙은 내부 결제 확정에 성공하기 전에 주문이 취소되어 주문 CANCELLED + 결제 FAILED가 된 거래에 적용한다. 일반적인 FAILED 거부보다 먼저 적용하며, 전액 환불 완료 건(REFUNDED)은 제외한다.

1. 클라이언트 요청은 JWT 소유권과 저장된 portonePaymentId 일치를, 웹훅은 서명과 저장된 거래 매핑을 검증한다. 입력받은 임의 외부 결제를 조회·취소하지 않는다.
2. 주문·결제 상태를 잠금 또는 조건부 갱신으로 재확인한다. pgAmount=0이면 외부 조회·취소 없이 클라이언트에는 409 ORDER_CANCELLED를 반환하고, 포인트 사용·적립을 실행하지 않는다.
3. pgAmount>0이면 서버가 저장된 ID로 PortOne의 현재 결제 상태와 취소 내역을 조회한다. 내부 FAILED만 보고 이 단계를 건너뛰지 않는다.
4. 승인 금액이 남아 있으면 DB TX 밖에서 잔여 승인액을 보상 취소한다. 중복 확정·웹훅은 같은 보상 작업으로 수렴시키며, 취소 결과와 잔여 승인액을 재확인해 이중 취소를 방지한다.
5. 보상 취소가 확인되었거나 현재 외부 승인 잔액이 없으면 클라이언트에는 409 ORDER_CANCELLED를 반환한다. 현재 미승인 상태여도 향후 발생한 승인 이벤트를 생략하는 근거로 사용하지 않는다.
6. 외부 조회 결과가 불명확하면 503 PAYMENT_VERIFICATION_UNAVAILABLE, 승인 후 보상 취소가 실패하거나 결과가 불명확하면 503 PAYMENT_COMPENSATION_UNCONFIRMED를 반환한다. 보상 필요 여부·결과와 확인용 식별자를 영속적으로 기록하며, 내부 FAILED 상태만으로 보상 완료를 표시하지 않는다.
7. 모든 분기에서 주문을 완료로 되돌리거나 이미 복구한 재고를 다시 늘리지 않는다. 클라이언트 확정과 웹훅은 같은 도메인 처리 결과를 사용한다. 웹훅의 HTTP 응답은 아래처럼 별도로 매핑한다.

| 도메인 처리 결과 | 클라이언트 결제 확정 | 웹훅 |
|---|---|---|
| 취소된 주문이며 외부 승인 잔액 없음 또는 보상 취소 확인 | 409 ORDER_CANCELLED | 200, 본문 없음; 해당 이벤트 처리 완료 |
| 외부 결제 조회 결과 불명 | 503 PAYMENT_VERIFICATION_UNAVAILABLE | 503 WEBHOOK_PROCESSING_FAILED; 처리 미완료 |
| 보상 취소 실패·결과 불명 | 503 PAYMENT_COMPENSATION_UNCONFIRMED | 503 WEBHOOK_PROCESSING_FAILED; 처리 미완료 |

보상 작업의 중복 방지, 승인·취소 식별자, 시도 결과와 재확인 대상은 영속적으로 추적해야 한다. 현재 payments.status=FAILED 또는 webhook-id 저장만으로 이를 대체할 수 없다. 정확한 저장 필드·제약조건과 서버 중단 후 복구 절차는 ERD 상세 설계에서 보완한다. 위 정책은 필요한 보상을 한 번에 성공시킨다는 보장이 아니다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 404 | PAYMENT_NOT_FOUND | 결제 없음 |
| 403 | RESOURCE_FORBIDDEN | 타인 결제 |
| 409 | PAYMENT_ID_MISMATCH | 내부 레코드와 외부 결제 ID 불일치 |
| 409 | PAYMENT_NOT_PAID | 외부 결제가 아직 승인되지 않음 |
| 409 | PAYMENT_FAILED | 지연 승인 예외가 아닌 확정 실패; 필요한 외부 정합성 확인·보상 절차 후 거부 |
| 409 | ORDER_CANCELLED | 결제 전 취소된 주문; 현재 외부 승인 잔액 없음 또는 보상 취소 확인 |
| 409 | PAYMENT_AMOUNT_MISMATCH | PG 승인 금액 불일치; 보상 취소 경로 |
| 409 | INSUFFICIENT_POINTS | 확정 시 포인트 부족; 외부 승인 건은 보상 취소 |
| 503 | PAYMENT_VERIFICATION_UNAVAILABLE | 외부 조회 실패·타임아웃으로 결과 불명 |
| 503 | PAYMENT_COMPENSATION_UNCONFIRMED | 외부 승인 후 보상 취소 미확인 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="ref-01"></a>

### REF-01 부분 또는 전액 환불 생성 (V1)

```http
POST /api/payments/{paymentId}/refunds
Authorization: Bearer {accessToken}
Content-Type: application/json
Idempotency-Key: refund-20261126-example-001
```

인증: Bearer JWT

경로 변수:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| paymentId | integer(int64) | 예 | 양수 자원 ID; 소유권 확인 |

추가 요청 헤더:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| Idempotency-Key | string | 예 | 1~64자 영문·숫자·하이픈·밑줄; 환불 작업마다 생성, 재전송은 같은 키 |

요청 본문:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| items | object[] | 예 | 환불할 상품 목록, 1개 이상 |
| items[].orderItemId | integer(int64) | 예 | 해당 결제 주문의 주문 상품 ID |
| items[].quantity | integer | 예 | 1 이상이며 잔여 환불 가능 수량 이하 |
| reason | string | 예 | 공백 제외 1~500자 |

```json
{
  "items": [
    {
      "orderItemId": 2001,
      "quantity": 1
    }
  ],
  "reason": "상품 한 개 환불"
}
```

정상 응답: **201 Created**, 응답 모델: **Refund**

```http
Location: /api/refunds/601
```

```json
{
  "success": true,
  "data": {
    "refundId": 601,
    "paymentId": 501,
    "status": "COMPLETED",
    "reason": "상품 한 개 환불",
    "totalAmount": 15000,
    "pointAmount": 5000,
    "pgAmount": 10000,
    "reclaimedPoints": 100,
    "pgCancelConfirmed": true,
    "pgCancelledAt": "2026-11-26T12:00:00Z",
    "failureReason": null,
    "items": [
      {
        "refundItemId": 701,
        "orderItemId": 2001,
        "quantity": 1,
        "pointAmount": 5000,
        "pgAmount": 10000
      }
    ],
    "createdAt": "2026-11-26T12:00:00Z",
    "updatedAt": "2026-11-26T12:00:00Z"
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

중복 요청 결과:

- 같은 키·동일한 요청의 환불이 이미 최종 완료되었으면 409 REFUND_ALREADY_PROCESSED로 거부하고 error.details에 기존 refundId와 statusUrl을 제공한다. 추가 DB 변경·PG 취소는 하지 않는다.

처리 규칙:

- Idempotency-Key는 refunds.request_key에 저장한다. DB 제약은 UNIQUE(payment_id, request_key)다. 같은 항목의 중복 orderItemId는 400으로 거부한다.
- 재전송 비교는 항목을 ID 순으로 정규화한 뒤 상품·수량·사유를 비교한다. 새 키만 발급해 같은 실패 환불을 다시 보내지 않는다.
- 소유권 확인 후 기존 동일 키와 본문 일치 여부를 먼저 확인하고, 신규 요청일 때 상태·잔여 수량을 검증한다. TX 안에서도 중복·상태·수량을 재검증한다. 전액 환불 뒤 같은 키의 재전송을 단순 상태 오류로 가리지 않는다. 금액은 서버가 가격 스냅샷으로 계산한다.
- 과제 정책대로 DB 변경을 먼저 커밋하고 PG 취소를 TX 밖에서 호출한다. 포인트 전액 결제는 PG 취소를 생략한다.
- 부분 환불은 주문완료를 유지한다. 전액 환불 시 결제 REFUNDED, 주문 CANCELLED로 전이한다.
- PG 취소 실패 후에도 이미 반영한 재고·포인트·환불 수량을 되돌리거나 중복 반영하지 않는다. 원래 키를 조회해 상태를 확인한다.
- status=COMPLETED만으로 최종 PG 취소 성공을 판단하지 않는다. pgAmount>0이면 pgCancelConfirmed까지 true여야 한다.
- 외부 취소 재시도·서버 중단 복구는 이 명세의 일반 환불 POST와 분리한다. 운영 재처리 공개 API는 제공하지 않는다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 400 | IDEMPOTENCY_KEY_REQUIRED | 키 없음 또는 형식 오류 |
| 403 | RESOURCE_FORBIDDEN | 타인 결제 |
| 404 | PAYMENT_NOT_FOUND | 결제 없음 |
| 404 | ORDER_ITEM_NOT_FOUND | 주문 상품 없음 |
| 409 | ORDER_ITEM_PAYMENT_MISMATCH | 다른 주문의 항목 |
| 409 | PAYMENT_NOT_REFUNDABLE | PAID 또는 PARTIALLY_REFUNDED가 아님 |
| 409 | REFUND_QUANTITY_EXCEEDED | 남은 환불 가능 수량 초과 |
| 409 | IDEMPOTENCY_KEY_CONFLICT | 같은 키로 다른 상품·수량·사유 요청 |
| 409 | REFUND_ALREADY_PROCESSED | 같은 키·동일 본문의 환불이 최종 완료됨; 기존 환불 조회 정보 제공 |
| 409 | REFUND_PROCESSING_OR_UNCONFIRMED | 같은 키의 PG 취소가 아직 확인되지 않음 |
| 409 | REFUND_REQUIRES_RECONCILIATION | 같은 키의 환불이 DB 반영 후 PG 실패 상태; 후속 정합화 필요 |
| 502 | REFUND_PG_CANCEL_FAILED | DB 반영 후 PG 취소 실패 |
| 503 | REFUND_PG_CANCEL_UNCONFIRMED | DB 반영 후 외부 취소 결과 불명 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="ref-02"></a>

### REF-02 결제별 환불 목록 조회 (V1)

```http
GET /api/payments/{paymentId}/refunds
Authorization: Bearer {accessToken}
```

인증: Bearer JWT

경로 변수:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| paymentId | integer(int64) | 예 | 양수 자원 ID; 소유권 확인 |

쿼리 파라미터:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| page | integer | 아니오 | 1 이상, 기본 1 |
| size | integer | 아니오 | 1~100, 기본 20 |

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **Page<Refund>**

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "refundId": 601,
        "paymentId": 501,
        "status": "COMPLETED",
        "reason": "상품 한 개 환불",
        "totalAmount": 15000,
        "pointAmount": 5000,
        "pgAmount": 10000,
        "reclaimedPoints": 100,
        "pgCancelConfirmed": true,
        "pgCancelledAt": "2026-11-26T12:00:00Z",
        "failureReason": null,
        "items": [
          {
            "refundItemId": 701,
            "orderItemId": 2001,
            "quantity": 1,
            "pointAmount": 5000,
            "pgAmount": 10000
          }
        ],
        "createdAt": "2026-11-26T12:00:00Z",
        "updatedAt": "2026-11-26T12:00:00Z"
      }
    ],
    "page": 1,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1,
    "hasNext": false
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 성공과 실패 환불을 모두 최신순으로 보여준다.
- FAILED 환불도 이미 DB의 환불 수량을 소비한 거래이므로 목록이나 집계에서 임의 제외하지 않는다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 404 | PAYMENT_NOT_FOUND | 결제 없음 |
| 403 | RESOURCE_FORBIDDEN | 타인 결제 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="ref-03"></a>

### REF-03 환불 상세 조회 (V1)

```http
GET /api/refunds/{refundId}
Authorization: Bearer {accessToken}
```

인증: Bearer JWT

경로 변수:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| refundId | integer(int64) | 예 | 양수 자원 ID; 소유권 확인 |

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **Refund**

```json
{
  "success": true,
  "data": {
    "refundId": 601,
    "paymentId": 501,
    "status": "COMPLETED",
    "reason": "상품 한 개 환불",
    "totalAmount": 15000,
    "pointAmount": 5000,
    "pgAmount": 10000,
    "reclaimedPoints": 100,
    "pgCancelConfirmed": true,
    "pgCancelledAt": "2026-11-26T12:00:00Z",
    "failureReason": null,
    "items": [
      {
        "refundItemId": 701,
        "orderItemId": 2001,
        "quantity": 1,
        "pointAmount": 5000,
        "pgAmount": 10000
      }
    ],
    "createdAt": "2026-11-26T12:00:00Z",
    "updatedAt": "2026-11-26T12:00:00Z"
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 환불 상태와 PG 취소 확인 여부를 함께 반환한다. 실패 사유는 민감 정보와 원본 PG 응답을 제거한 메시지다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 404 | REFUND_NOT_FOUND | 환불 없음 |
| 403 | RESOURCE_FORBIDDEN | 타인 환불 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="point-01"></a>

### POINT-01 내 포인트 잔액 조회 (V1)

```http
GET /api/members/me/points
Authorization: Bearer {accessToken}
```

인증: Bearer JWT

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **PointBalance**

```json
{
  "success": true,
  "data": {
    "balance": 40200
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 음수 잔액도 그대로 반환한다. 환불 시 적립 회수로 음수가 될 수 있다.

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="point-02"></a>

### POINT-02 내 포인트 원장 조회 (V1)

```http
GET /api/members/me/point-transactions
Authorization: Bearer {accessToken}
```

인증: Bearer JWT

쿼리 파라미터:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| type | enum | 아니오 | USE, EARN, RESTORE, RECLAIM, INITIAL_GRANT |
| page | integer | 아니오 | 1 이상, 기본 1 |
| size | integer | 아니오 | 1~100, 기본 20 |

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **Page<PointTransaction>**

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "transactionId": 403,
        "paymentId": 501,
        "refundId": null,
        "type": "EARN",
        "amount": 200,
        "createdAt": "2026-11-26T12:00:00Z"
      },
      {
        "transactionId": 402,
        "paymentId": 501,
        "refundId": null,
        "type": "USE",
        "amount": -10000,
        "createdAt": "2026-11-26T12:00:00Z"
      },
      {
        "transactionId": 401,
        "paymentId": null,
        "refundId": null,
        "type": "INITIAL_GRANT",
        "amount": 50000,
        "createdAt": "2026-11-26T11:00:00Z"
      }
    ],
    "page": 1,
    "size": 20,
    "totalElements": 3,
    "totalPages": 1,
    "hasNext": false
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 최신순(createdAt DESC, id DESC)으로 반환한다.
- amount는 사용·적립 회수이면 음수, 적립·사용 복구·초기 지급이면 양수다.
- INITIAL_GRANT는 ERD 초안의 학습용 제안이다. 초기 잔액 0만 사용하면 생략할 수 있다.
- 충전·임의 지급·원장 수정·원장 삭제 API는 제공하지 않는다.

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="web-01"></a>

### WEB-01 PortOne 웹훅 수신 (V1)

```http
POST /api/webhooks/portone
Content-Type: application/json
webhook-id: msg_example_001
webhook-timestamp: 1795694400
webhook-signature: v1,REPLACE_WITH_REAL_SIGNATURE
```

인증: JWT 없음; PortOne 서명 검증 필수

추가 요청 헤더:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| webhook-id | string | 예 | Standard Webhooks 이벤트 ID; 저장 시 UNIQUE |
| webhook-timestamp | string | 예 | 서명 검증용 전송 시각 |
| webhook-signature | string | 예 | 서명값; 운영 값은 노출하지 않음 |

요청 본문:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| type | string | 예 | PortOne 이벤트 종류 |
| timestamp | string(date-time) | 예 | 이벤트 발생 시각 |
| data | object | 예 | 이벤트별 데이터; 결제 이벤트에서 paymentId 포함 |

```json
{
  "type": "Transaction.Paid",
  "timestamp": "2026-11-26T12:00:00Z",
  "data": {
    "storeId": "store-example",
    "paymentId": "pay-11111111-1111-4111-8111-111111111111",
    "transactionId": "transaction-example"
  }
}
```

정상 응답: **200 OK**, 응답 모델: **없음**

응답 본문 없음.

처리 규칙:

- 본문을 JSON으로 재직렬화하기 전 원본 텍스트와 헤더로 공식 SDK/Standard Webhooks 서명을 검증한다. 일반 소비자 API와 달리 알 수 없는 이벤트 종류·추가 필드를 허용하고 무시할 수 있다.
- 저장된 portonePaymentId로 PortOne을 조회하여 현재 상태와 금액을 확인하고, 클라이언트 확정과 동일한 도메인 서비스를 호출한다.
- 이미 처리완료된 이벤트와 중복 결제 확정은 변경 없이 200을 반환한다. 단순히 webhook-id가 존재하거나 내부 결제가 FAILED라는 이유로 미완료 이벤트를 생략하지 않는다.
- 결제 전 취소 후 도착한 승인 이벤트는 PAY-02의 지연 승인 처리 규칙을 우선 적용한다. 현재 외부 상태를 확인해 필요한 보상 취소를 마친 뒤 200을 반환한다. 조회 불명·보상 취소 실패/미확인은 503이며 이벤트를 처리완료로 표시하지 않는다. 클라이언트용 409 ORDER_CANCELLED를 웹훅 HTTP 응답에 그대로 사용하지 않는다.
- 지원하지 않는 종류나 우리 서비스와 관련 없는 유효한 이벤트는 IGNORED로 기록 후 200을 반환하는 안이다. 일시적인 DB·외부 조회 오류는 503이다.
- 취소 웹훅은 기존 환불과 대조하며 포인트·재고를 다시 적용하지 않는다. 내부 환불로 설명되지 않는 외부 취소는 정합성 확인 대상으로 남긴다.
- V2에서는 sub- 접두어 등으로 구독 청구서와 일반 결제를 구분해 각각의 상태 동기화 로직으로 보낸다. 두 테이블의 UNIQUE만으로 외부 ID의 전역 유일성이 보장되지는 않는다.
- 웹훅 본문의 paymentId는 우리 portonePaymentId이고 transactionId는 PortOne의 시도 식별자다. 내부 DB paymentId와 혼동하지 않는다.
- 200은 전달 확인이며 응답 본문을 보내지 않는 계약이다. 개발용 JSON 예시는 실제 서명이 아니므로 콘솔 또는 올바르게 서명한 테스트 요청을 사용한다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 400 | INVALID_WEBHOOK | 잘못된 본문 또는 서명·타임스탬프 검증 실패 |
| 503 | WEBHOOK_PROCESSING_FAILED | 처리가 끝나지 않았고 재전송이 필요한 일시 오류 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="grade-01"></a>

### GRADE-01 멤버십 등급 정책 조회 (V2)

```http
GET /api/membership-grades
```

인증: 불필요

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **GradeList**

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "gradeId": 1,
        "name": "NORMAL",
        "minimumAmount": 0,
        "earningRate": 0.01
      },
      {
        "gradeId": 2,
        "name": "VIP",
        "minimumAmount": 50000,
        "earningRate": 0.05
      },
      {
        "gradeId": 3,
        "name": "VVIP",
        "minimumAmount": 100000,
        "earningRate": 0.1
      }
    ]
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 적립률 0.01은 1%다. 등급 변경·적립률 수정 API는 회원에게 제공하지 않는다.

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="grade-02"></a>

### GRADE-02 내 멤버십 조회 (V2)

```http
GET /api/members/me/membership
Authorization: Bearer {accessToken}
```

인증: Bearer JWT

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **Membership**

```json
{
  "success": true,
  "data": {
    "grade": {
      "gradeId": 2,
      "name": "VIP",
      "minimumAmount": 50000,
      "earningRate": 0.05
    },
    "cumulativeAmount": 70000,
    "nextGrade": {
      "name": "VVIP",
      "minimumAmount": 100000,
      "remainingAmount": 30000
    },
    "gradeUpdatedAt": "2026-11-26T12:00:00Z"
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 누적 기준은 이 초안에서 주문 총액 − 환불 총액을 제안한다. PG 금액 기준 여부와 구독 청구 포함 여부는 미확정이다.
- 최고 등급이면 nextGrade는 null이다. 회원 가입 시 NORMAL 멤버십 생성이 전제다.
- 결제 직전 등급으로 이번 적립률을 정하고 결제·환불 TX 안에서 누적 금액과 등급을 갱신한다. 별도 공개 갱신 API는 없다.

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="plan-01"></a>

### PLAN-01 구독 요금제 목록 조회 (V2)

```http
GET /api/subscription-plans
```

인증: 불필요

쿼리 파라미터:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| page | integer | 아니오 | 1 이상, 기본 1 |
| size | integer | 아니오 | 1~100, 기본 20 |

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **Page<SubscriptionPlan>**

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "planId": 91,
        "name": "기본 구독",
        "monthlyAmount": 9900,
        "description": "예시 월간 요금제",
        "createdAt": "2026-11-26T12:00:00Z",
        "updatedAt": "2026-11-26T12:00:00Z"
      }
    ],
    "page": 1,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1,
    "hasNext": false
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 요금제는 더미 데이터로 준비한다. 관리자 요금제 CRUD는 이번 범위에 추가하지 않는다.

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="plan-02"></a>

### PLAN-02 구독 요금제 상세 조회 (V2)

```http
GET /api/subscription-plans/{planId}
```

인증: 불필요

경로 변수:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| planId | integer(int64) | 예 | 양수 요금제 ID; 존재 여부 확인 |

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **SubscriptionPlan**

```json
{
  "success": true,
  "data": {
    "planId": 91,
    "name": "기본 구독",
    "monthlyAmount": 9900,
    "description": "예시 월간 요금제",
    "createdAt": "2026-11-26T12:00:00Z",
    "updatedAt": "2026-11-26T12:00:00Z"
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 현재 가격은 신규 청구의 기준이다. 기존 청구서 금액을 변경하지 않는다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 404 | PLAN_NOT_FOUND | 요금제 없음 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="method-01"></a>

### METHOD-01 발급된 빌링키 등록 (V2)

```http
POST /api/payment-methods
Authorization: Bearer {accessToken}
Content-Type: application/json
```

인증: Bearer JWT

요청 본문:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| billingKey | string | 예 | PortOne SDK에서 발급한 빌링키, 최대 255자 |

```json
{
  "billingKey": "billing-key-example"
}
```

정상 응답: **201 Created**, 응답 모델: **PaymentMethod**

```http
Location: /api/payment-methods/81
```

```json
{
  "success": true,
  "data": {
    "paymentMethodId": 81,
    "cardCompany": "예시카드",
    "status": "ACTIVE",
    "isDefault": false,
    "createdAt": "2026-11-26T12:00:00Z",
    "updatedAt": "2026-11-26T12:00:00Z"
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

다른 정상 결과:

- 같은 회원이 이미 등록한 동일 빌링키이고 기존 수단이 ACTIVE인 경우에만 200으로 기존 결제 수단을 반환한다. DELETED·EXPIRED 수단을 반환하거나 자동 복원하지 않는다.

처리 규칙:

- 브라우저에서 PortOne SDK로 빌링키를 발급한 뒤 호출한다. 카드 번호·CVC·비밀번호를 우리 API에 보내지 않는다.
- 서버가 PortOne에서 빌링키의 유효성·가맹점·카드사 정보를 확인한다. cardCompany는 검증한 정보로 저장한다.
- 빌링키를 현재 회원의 발급 작업에 귀속시키는 검증 절차는 구현 전에 구체화해야 한다. 조회 성공 또는 클라이언트 customerId만으로 소유권 증명이 끝났다고 가정하지 않는다.
- 응답과 로그에 원본 billingKey를 노출하지 않는다. 일반 응답의 paymentMethodId로 이후 구독을 요청한다.
- 신규 수단의 isDefault 기본값은 false다. ACTIVE 중복 등록의 200 응답은 기존 기본 수단 설정을 유지한다. 기본 결제 수단 지정은 별도 PATCH를 사용한다.
- 동일 회원의 동일 키가 DELETED이면 409 PAYMENT_METHOD_DELETED, EXPIRED이면 409 PAYMENT_METHOD_NOT_ACTIVE다. 이 상태 판정이 신규 키 등록 절차보다 우선하며, DELETED → ACTIVE 복원은 제공하지 않는다.
- 삭제한 수단을 다시 사용하려면 새로 발급한 유효한 빌링키로 등록한다. 같은 카드를 새 키로 등록하는 것은 허용하지만 삭제된 동일 키를 재사용하지 않는다. UNIQUE(billing_key)는 삭제된 행에도 유지하며 중복 요청을 원자적으로 판정한다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 409 | BILLING_KEY_CONFLICT | 다른 회원 등에 이미 귀속된 빌링키 |
| 409 | PAYMENT_METHOD_DELETED | 동일 회원의 동일 빌링키가 DELETED; 자동 복원하지 않음 |
| 409 | PAYMENT_METHOD_NOT_ACTIVE | 동일 회원의 동일 빌링키가 EXPIRED |
| 400 | INVALID_BILLING_KEY | 사용할 수 없는 빌링키 |
| 503 | BILLING_KEY_VERIFICATION_UNAVAILABLE | 외부 조회 실패 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="method-02"></a>

### METHOD-02 내 결제 수단 목록 조회 (V2)

```http
GET /api/payment-methods
Authorization: Bearer {accessToken}
```

인증: Bearer JWT

쿼리 파라미터:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| status | enum | 아니오 | ACTIVE(기본), DELETED, EXPIRED |
| page | integer | 아니오 | 1 이상, 기본 1 |
| size | integer | 아니오 | 1~100, 기본 20 |

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **Page<PaymentMethod>**

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "paymentMethodId": 81,
        "cardCompany": "예시카드",
        "status": "ACTIVE",
        "isDefault": false,
        "createdAt": "2026-11-26T12:00:00Z",
        "updatedAt": "2026-11-26T12:00:00Z"
      }
    ],
    "page": 1,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1,
    "hasNext": false
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 본인 결제 수단만 반환하며 원본 빌링키는 제외한다.

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="method-03"></a>

### METHOD-03 결제 수단 상세 조회 (V2)

```http
GET /api/payment-methods/{paymentMethodId}
Authorization: Bearer {accessToken}
```

인증: Bearer JWT

경로 변수:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| paymentMethodId | integer(int64) | 예 | 양수 자원 ID; 소유권 확인 |

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **PaymentMethod**

```json
{
  "success": true,
  "data": {
    "paymentMethodId": 81,
    "cardCompany": "예시카드",
    "status": "ACTIVE",
    "isDefault": false,
    "createdAt": "2026-11-26T12:00:00Z",
    "updatedAt": "2026-11-26T12:00:00Z"
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 삭제·만료 상태도 소유자에게 이력 조회를 허용하는 안이다. 실제 사용은 ACTIVE만 허용한다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 404 | PAYMENT_METHOD_NOT_FOUND | 결제 수단 없음 |
| 403 | RESOURCE_FORBIDDEN | 타인 결제 수단 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="method-04"></a>

### METHOD-04 기본 결제 수단 설정 (V2)

```http
PATCH /api/payment-methods/{paymentMethodId}
Authorization: Bearer {accessToken}
Content-Type: application/merge-patch+json
```

인증: Bearer JWT

경로 변수:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| paymentMethodId | integer(int64) | 예 | 양수 자원 ID; 소유권 확인 |

요청 본문:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| isDefault | boolean | 예 | 기본 결제 수단 지정 또는 해제 |

```json
{
  "isDefault": true
}
```

정상 응답: **200 OK**, 응답 모델: **PaymentMethod**

```json
{
  "success": true,
  "data": {
    "paymentMethodId": 81,
    "cardCompany": "예시카드",
    "status": "ACTIVE",
    "isDefault": true,
    "createdAt": "2026-11-26T12:00:00Z",
    "updatedAt": "2026-11-26T12:00:00Z"
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- true 지정 시 같은 회원의 다른 기본 결제 수단을 해제하는 처리를 같은 TX에서 수행한다.
- 기본 수단은 최대 하나라는 정책을 제안한다. false로 모두 해제하는 것은 허용한다. 구독은 명시한 paymentMethodId를 계속 사용한다.
- 회원 잠금 또는 조건부 고유 제약을 구현한다. UNIQUE(member_id, is_default)는 일반 카드까지 하나로 제한하므로 사용하지 않는다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 404 | PAYMENT_METHOD_NOT_FOUND | 결제 수단 없음 |
| 403 | RESOURCE_FORBIDDEN | 타인 결제 수단 |
| 409 | PAYMENT_METHOD_NOT_ACTIVE | 사용할 수 없는 상태 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="method-05"></a>

### METHOD-05 결제 수단 삭제 (V2)

```http
DELETE /api/payment-methods/{paymentMethodId}
Authorization: Bearer {accessToken}
```

인증: Bearer JWT

경로 변수:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| paymentMethodId | integer(int64) | 예 | 양수 자원 ID; 소유권 확인 |

요청 본문:

없음.

정상 응답: **204 No Content**, 응답 모델: **없음**

응답 본문 없음.

처리 규칙:

- 활성 구독이 참조하지 않는 결제 수단을 DELETED로 변경하고 isDefault를 false로 만든다. 물리 삭제하지 않는다.
- 없거나 이미 삭제된 본인 결제 수단은 204다. 이 DELETE는 우리 서비스에서 사용을 중지하는 소프트 삭제이며, PortOne 빌링키 폐기는 현재 API 계약에 포함하지 않는다.
- 구독 시작·청구·기본 수단 설정에서는 본인 소유 ACTIVE 상태를 다시 검증한다. 기존 구독·청구 이력은 유지한다. DELETED 수단은 동일 키 재등록으로 복원하지 않으며 METHOD-01의 409 계약을 적용한다.
- 외부 빌링키까지 폐기하는 기능은 향후 별도로 설계한다. 로컬 DELETED를 PortOne에서도 삭제되었다는 뜻으로 해석하지 않는다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 403 | RESOURCE_FORBIDDEN | 타인 결제 수단 |
| 409 | PAYMENT_METHOD_IN_USE | 활성 구독에서 사용 중 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="sub-01"></a>

### SUB-01 구독 시작 및 첫 결제 (V2)

```http
POST /api/subscriptions
Authorization: Bearer {accessToken}
Content-Type: application/json
```

인증: Bearer JWT

요청 본문:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| planId | integer(int64) | 예 | 요금제 ID |
| paymentMethodId | integer(int64) | 예 | 본인 소유 ACTIVE 결제 수단 ID |

```json
{
  "planId": 91,
  "paymentMethodId": 81
}
```

정상 응답: **201 Created**, 응답 모델: **SubscriptionStart**

```http
Location: /api/subscriptions/101
```

```json
{
  "success": true,
  "data": {
    "subscriptionId": 101,
    "planId": 91,
    "planName": "기본 구독",
    "paymentMethodId": 81,
    "status": "ACTIVE",
    "nextBillingDate": "2026-12-26",
    "startedAt": "2026-11-26T12:00:00Z",
    "cancelledAt": null,
    "initialInvoiceStatus": "SUCCEEDED",
    "createdAt": "2026-11-26T12:00:00Z",
    "updatedAt": "2026-11-26T12:00:00Z",
    "initialInvoice": {
      "invoiceId": 111,
      "subscriptionId": 101,
      "periodStart": "2026-11-26",
      "periodEnd": "2026-12-25",
      "portonePaymentId": "sub-22222222-2222-4222-8222-222222222222",
      "amount": 9900,
      "status": "SUCCEEDED",
      "paidAt": "2026-11-26T12:00:00Z",
      "failureReason": null,
      "createdAt": "2026-11-26T12:00:00Z",
      "updatedAt": "2026-11-26T12:00:00Z"
    }
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 이번 명세는 같은 회원·요금제의 중복 ACTIVE 구독을 금지하는 안을 제안한다. 경쟁 요청도 막는 DB 고유성 설계를 V2 ERD에 추가 확정해야 한다.
- TX ①에서 구독 ACTIVE 및 청구서 PENDING을 생성하고 서버가 신규 외부 결제 ID와 요금제 가격 스냅샷을 기록한다.
- TX 밖에서 빌링키 결제를 호출하고 TX ②에서 성공 청구서를 SUCCEEDED로 반영한다. 정상 첫 결제 확인 후 201을 반환한다.
- 첫 결제 거절이 확정되면 청구서 FAILED, 구독 CANCELLED로 정리하고 409를 반환한다. 오류 details에는 subscriptionId와 invoiceId를 포함한다.
- 외부 결과가 불명확하면 청구서 PENDING과 확인 정보를 유지하고 503으로 해당 식별자를 반환한다. 같은 외부 결제 ID로 재조회한 뒤 수렴한다.
- 사전 INSERT의 ACTIVE만으로 첫 결제 성공이나 이용 권한을 판정하지 않는다. initialInvoiceStatus=SUCCEEDED까지 확인한다.
- 일반 orders/payments를 만들지 않는다. 구독 청구서에만 결제를 기록한다.
- 첫 결제 결과 불명·서버 중단 건의 자동 복구와 실제 이용 권한 정책은 상세 설계가 필요하다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 404 | PLAN_NOT_FOUND | 요금제 없음 |
| 404 | PAYMENT_METHOD_NOT_FOUND | 결제 수단 없음 |
| 403 | RESOURCE_FORBIDDEN | 타인 결제 수단 |
| 409 | PAYMENT_METHOD_NOT_ACTIVE | 사용 불가 결제 수단 |
| 409 | SUBSCRIPTION_ALREADY_ACTIVE | 동일 회원·요금제의 활성 구독 존재 |
| 409 | INITIAL_PAYMENT_FAILED | 첫 결제 거절 확정; 구독 정리 |
| 503 | INITIAL_PAYMENT_UNCONFIRMED | 첫 결제 결과 불명; 무조건 새 구독 생성 금지 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="sub-02"></a>

### SUB-02 내 구독 목록 조회 (V2)

```http
GET /api/subscriptions
Authorization: Bearer {accessToken}
```

인증: Bearer JWT

쿼리 파라미터:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| status | enum | 아니오 | ACTIVE, CANCELLED; 미입력 시 전체 |
| page | integer | 아니오 | 1 이상, 기본 1 |
| size | integer | 아니오 | 1~100, 기본 20 |

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **Page<Subscription>**

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "subscriptionId": 101,
        "planId": 91,
        "planName": "기본 구독",
        "paymentMethodId": 81,
        "status": "ACTIVE",
        "nextBillingDate": "2026-12-26",
        "startedAt": "2026-11-26T12:00:00Z",
        "cancelledAt": null,
        "initialInvoiceStatus": "SUCCEEDED",
        "createdAt": "2026-11-26T12:00:00Z",
        "updatedAt": "2026-11-26T12:00:00Z"
      }
    ],
    "page": 1,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1,
    "hasNext": false
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 본인 구독만 최신순으로 조회한다. 첫 청구 상태를 함께 보여준다.

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="sub-03"></a>

### SUB-03 구독 상세 조회 (V2)

```http
GET /api/subscriptions/{subscriptionId}
Authorization: Bearer {accessToken}
```

인증: Bearer JWT

경로 변수:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| subscriptionId | integer(int64) | 예 | 양수 자원 ID; 소유권 확인 |

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **Subscription**

```json
{
  "success": true,
  "data": {
    "subscriptionId": 101,
    "planId": 91,
    "planName": "기본 구독",
    "paymentMethodId": 81,
    "status": "ACTIVE",
    "nextBillingDate": "2026-12-26",
    "startedAt": "2026-11-26T12:00:00Z",
    "cancelledAt": null,
    "initialInvoiceStatus": "SUCCEEDED",
    "createdAt": "2026-11-26T12:00:00Z",
    "updatedAt": "2026-11-26T12:00:00Z"
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- nextBillingDate는 KST 날짜다. 원본 빌링키는 반환하지 않는다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 404 | SUBSCRIPTION_NOT_FOUND | 구독 없음 |
| 403 | RESOURCE_FORBIDDEN | 타인 구독 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="sub-04"></a>

### SUB-04 구독 해지 (V2)

```http
PATCH /api/subscriptions/{subscriptionId}
Authorization: Bearer {accessToken}
Content-Type: application/merge-patch+json
```

인증: Bearer JWT

경로 변수:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| subscriptionId | integer(int64) | 예 | 양수 자원 ID; 소유권 확인 |

요청 본문:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| status | enum | 예 | CANCELLED만 허용 |

```json
{
  "status": "CANCELLED"
}
```

정상 응답: **200 OK**, 응답 모델: **Subscription**

```json
{
  "success": true,
  "data": {
    "subscriptionId": 101,
    "planId": 91,
    "planName": "기본 구독",
    "paymentMethodId": 81,
    "status": "CANCELLED",
    "nextBillingDate": "2026-12-26",
    "startedAt": "2026-11-26T12:00:00Z",
    "cancelledAt": "2026-11-26T12:00:00Z",
    "initialInvoiceStatus": "SUCCEEDED",
    "createdAt": "2026-11-26T12:00:00Z",
    "updatedAt": "2026-11-26T12:00:00Z"
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- ACTIVE → CANCELLED로 변경하고 다음 자동 청구 대상에서 제외한다. 재활성화·요금제 변경·수단 교체는 현재 공개 API에 추가하지 않는다.
- 이미 해지된 구독에 동일 요청을 보내면 기존 cancelledAt을 유지하고 200이다.
- 해지 자체가 과거 청구의 환불을 의미하지 않는다. 구독 환불 API는 이번 과제 명세 범위 밖이다.
- 청구 중 해지와 동시에 PG 승인이 발생하는 경우의 과금·보상 정책은 구현 전에 확정한다. 상태 확인만으로 외부 호출 경쟁까지 해결된다고 가정하지 않는다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 404 | SUBSCRIPTION_NOT_FOUND | 구독 없음 |
| 403 | RESOURCE_FORBIDDEN | 타인 구독 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

<a id="sub-05"></a>

### SUB-05 구독 청구서 목록 조회 (V2)

```http
GET /api/subscriptions/{subscriptionId}/invoices
Authorization: Bearer {accessToken}
```

인증: Bearer JWT

경로 변수:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| subscriptionId | integer(int64) | 예 | 양수 자원 ID; 소유권 확인 |

쿼리 파라미터:

| 이름 | 타입 | 필수 | 조건·의미 |
|---|---|---|---|
| status | enum | 아니오 | PENDING, SUCCEEDED, FAILED |
| page | integer | 아니오 | 1 이상, 기본 1 |
| size | integer | 아니오 | 1~100, 기본 20 |

요청 본문:

없음.

정상 응답: **200 OK**, 응답 모델: **Page<SubscriptionInvoice>**

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "invoiceId": 111,
        "subscriptionId": 101,
        "periodStart": "2026-11-26",
        "periodEnd": "2026-12-25",
        "portonePaymentId": "sub-22222222-2222-4222-8222-222222222222",
        "amount": 9900,
        "status": "SUCCEEDED",
        "paidAt": "2026-11-26T12:00:00Z",
        "failureReason": null,
        "createdAt": "2026-11-26T12:00:00Z",
        "updatedAt": "2026-11-26T12:00:00Z"
      }
    ],
    "page": 1,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1,
    "hasNext": false
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

처리 규칙:

- 청구 기간 역순(periodStart DESC, id DESC)으로 성공·실패·대기 이력을 조회한다.
- 자동 재청구·스케줄러 실행 API를 일반 사용자에게 제공하지 않는다.

주요 오류:

| HTTP | 코드 | 조건 |
|---|---|---|
| 404 | SUBSCRIPTION_NOT_FOUND | 구독 없음 |
| 403 | RESOURCE_FORBIDDEN | 타인 구독 |

보호 API의 공통 401·403, 입력이 있는 API의 공통 400·415, 내부 예외 500은 해당되는 경우 함께 적용한다.

## 5. 응답 모델 필드 설명

아래 모델은 data 안의 구조다. Page<T>의 items에는 해당 T가 들어간다. 객체의 nullable 여부는 문맥과 상태를 함께 확인한다.

### Member

| 필드 | 타입 | 의미 |
|---|---|---|
| memberId | integer | 회원 ID |
| email | string | 로그인 이메일 |
| name | string | 이름 |
| phoneNumber | string | 전화번호 |
| pointBalance | integer | 회원의 현재 포인트 잔액; 음수 허용 |
| createdAt | string(date-time) | 생성 시각, ISO 8601 UTC |

### Token

| 필드 | 타입 | 의미 |
|---|---|---|
| accessToken | string | 발급된 JWT; 예시 값은 실제 토큰이 아님 |
| tokenType | string | Bearer |
| expiresIn | integer | 토큰 만료까지의 초 |

### ProductSummary

| 필드 | 타입 | 의미 |
|---|---|---|
| productId | integer | 상품 ID |
| name | string | 이름 |
| price | integer | 현재 상품 판매가 |
| stock | integer | 현재 재고 |
| category | string | 카테고리 코드 |
| saleStatus | string | 상품 판매 상태 |
| outOfStock | boolean | stock = 0 파생값 |
| createdAt | string(date-time) | 생성 시각, ISO 8601 UTC |

### ProductDetail

| 필드 | 타입 | 의미 |
|---|---|---|
| productId | integer | 상품 ID |
| name | string | 이름 |
| price | integer | 현재 상품 판매가 |
| stock | integer | 현재 재고 |
| category | string | 카테고리 코드 |
| saleStatus | string | 상품 판매 상태 |
| outOfStock | boolean | stock = 0 파생값 |
| createdAt | string(date-time) | 생성 시각, ISO 8601 UTC |
| description | string 또는 null | 설명 |
| updatedAt | string(date-time) | 수정 시각, ISO 8601 UTC |

### CartItem

| 필드 | 타입 | 의미 |
|---|---|---|
| cartItemId | integer | 장바구니 항목 ID |
| productId | integer | 상품 ID |
| productName | string | 상품명; 주문 안에서는 주문 시점 스냅샷 |
| unitPrice | integer | 개당 가격; 주문 안에서는 주문 시점 스냅샷 |
| quantity | integer | 수량 |
| lineAmount | integer | unitPrice × quantity |
| stock | integer | 현재 재고 |
| saleStatus | string | 상품 판매 상태 |
| orderable | boolean | 현재 시점 주문 가능 여부 |

### Cart

| 필드 | 타입 | 의미 |
|---|---|---|
| cartId | integer | 본인 장바구니 ID |
| items | array | 목록 또는 하위 항목 |
| items[].cartItemId | integer | 장바구니 항목 ID |
| items[].productId | integer | 상품 ID |
| items[].productName | string | 상품명; 주문 안에서는 주문 시점 스냅샷 |
| items[].unitPrice | integer | 개당 가격; 주문 안에서는 주문 시점 스냅샷 |
| items[].quantity | integer | 수량 |
| items[].lineAmount | integer | unitPrice × quantity |
| items[].stock | integer | 현재 재고 |
| items[].saleStatus | string | 상품 판매 상태 |
| items[].orderable | boolean | 현재 시점 주문 가능 여부 |
| totalAmount | integer | 해당 표현의 합계 금액 |

### CheckoutPreview

| 필드 | 타입 | 의미 |
|---|---|---|
| items | array | 목록 또는 하위 항목 |
| items[].cartItemId | integer | 장바구니 항목 ID |
| items[].productId | integer | 상품 ID |
| items[].productName | string | 상품명; 주문 안에서는 주문 시점 스냅샷 |
| items[].unitPrice | integer | 개당 가격; 주문 안에서는 주문 시점 스냅샷 |
| items[].quantity | integer | 수량 |
| items[].lineAmount | integer | unitPrice × quantity |
| items[].stock | integer | 현재 재고 |
| items[].saleStatus | string | 상품 판매 상태 |
| items[].orderable | boolean | 현재 시점 주문 가능 여부 |
| totalAmount | integer | 해당 표현의 합계 금액 |
| availablePoints | integer | 현재 잔액에서 사용할 수 있는 포인트; 음수 잔액이면 0 |
| allItemsOrderable | boolean | 모든 선택 항목이 현재 주문 가능한지 |

### OrderSummary

| 필드 | 타입 | 의미 |
|---|---|---|
| orderId | integer | 주문 내부 ID |
| orderNo | string | 고객 노출용 고유 주문번호 |
| status | string | 리소스별 상태; 상태 코드 표 참고 |
| totalAmount | integer | 해당 표현의 합계 금액 |
| usedPoints | integer | 주문 생성 시 사용하기로 한 포인트 |
| itemCount | integer | 서로 다른 주문 상품 행 수 |
| totalQuantity | integer | 상품 수량 합계 |
| createdAt | string(date-time) | 생성 시각, ISO 8601 UTC |

### OrderDetail

| 필드 | 타입 | 의미 |
|---|---|---|
| orderId | integer | 주문 내부 ID |
| orderNo | string | 고객 노출용 고유 주문번호 |
| status | string | 리소스별 상태; 상태 코드 표 참고 |
| totalAmount | integer | 해당 표현의 합계 금액 |
| usedPoints | integer | 주문 생성 시 사용하기로 한 포인트 |
| items | array | 목록 또는 하위 항목 |
| items[].orderItemId | integer | 주문 상품 ID |
| items[].productId | integer | 상품 ID |
| items[].productName | string | 상품명; 주문 안에서는 주문 시점 스냅샷 |
| items[].unitPrice | integer | 개당 가격; 주문 안에서는 주문 시점 스냅샷 |
| items[].quantity | integer | 수량 |
| items[].lineAmount | integer | unitPrice × quantity |
| items[].refundedQuantity | integer | DB에 반영된 누적 환불 수량; 실패 PG 환불도 포함 |
| items[].refundableQuantity | integer | 결제 상태가 PAID 또는 PARTIALLY_REFUNDED이면 quantity − refundedQuantity, 나머지는 0. 조회 시점의 파생값이며 환불 실행 시 재검증 |
| payment | object | 해당 주문의 결제 표현 |
| payment.paymentId | integer | 일반 결제 내부 ID |
| payment.orderId | integer | 주문 내부 ID |
| payment.portonePaymentId | string | 서버가 발급한 외부 결제 식별자 |
| payment.orderAmount | integer | 결제 대상 주문 총액 |
| payment.pointAmount | integer | 결제의 포인트 사용액 또는 환불의 포인트 반환액 |
| payment.pgAmount | integer | PG 결제액 또는 PG 환불액 |
| payment.earnedPoints | integer | 확정 시 적립 포인트 스냅샷 |
| payment.status | string | 리소스별 상태; 상태 코드 표 참고 |
| payment.paidAt | string(date-time) | 성공 시각, 대기·실패이면 null 가능 |
| payment.createdAt | string(date-time) | 생성 시각, ISO 8601 UTC |
| payment.updatedAt | string(date-time) | 수정 시각, ISO 8601 UTC |
| createdAt | string(date-time) | 생성 시각, ISO 8601 UTC |
| updatedAt | string(date-time) | 수정 시각, ISO 8601 UTC |

### Payment

| 필드 | 타입 | 의미 |
|---|---|---|
| paymentId | integer | 일반 결제 내부 ID |
| orderId | integer | 주문 내부 ID |
| portonePaymentId | string | 서버가 발급한 외부 결제 식별자 |
| orderAmount | integer | 결제 대상 주문 총액 |
| pointAmount | integer | 결제의 포인트 사용액 또는 환불의 포인트 반환액 |
| pgAmount | integer | PG 결제액 또는 PG 환불액 |
| earnedPoints | integer | 확정 시 적립 포인트 스냅샷 |
| status | string | 리소스별 상태; 상태 코드 표 참고 |
| paidAt | string(date-time) | 성공 시각, 대기·실패이면 null 가능 |
| createdAt | string(date-time) | 생성 시각, ISO 8601 UTC |
| updatedAt | string(date-time) | 수정 시각, ISO 8601 UTC |

### Refund

| 필드 | 타입 | 의미 |
|---|---|---|
| refundId | integer | 환불 ID; 원장에서는 원인 환불 ID |
| paymentId | integer | 일반 결제 내부 ID |
| status | string | 리소스별 상태; 상태 코드 표 참고 |
| reason | string | 환불 사유 |
| totalAmount | integer | 해당 표현의 합계 금액 |
| pointAmount | integer | 결제의 포인트 사용액 또는 환불의 포인트 반환액 |
| pgAmount | integer | PG 결제액 또는 PG 환불액 |
| reclaimedPoints | integer | 이번 환불에서 회수할 적립 포인트 |
| pgCancelConfirmed | boolean | pgAmount = 0 또는 pgCancelledAt 존재 시 true |
| pgCancelledAt | string(date-time) | PG 취소 성공 확인 시각; pgAmount=0이면 null 가능 |
| failureReason | string 또는 null | 민감 정보가 제거된 실패 사유 |
| items | array | 목록 또는 하위 항목 |
| items[].refundItemId | integer | 환불 상품 ID |
| items[].orderItemId | integer | 주문 상품 ID |
| items[].quantity | integer | 수량 |
| items[].pointAmount | integer | 결제의 포인트 사용액 또는 환불의 포인트 반환액 |
| items[].pgAmount | integer | PG 결제액 또는 PG 환불액 |
| createdAt | string(date-time) | 생성 시각, ISO 8601 UTC |
| updatedAt | string(date-time) | 수정 시각, ISO 8601 UTC |

### PointBalance

| 필드 | 타입 | 의미 |
|---|---|---|
| balance | integer | 현재 포인트 잔액, members.point_balance와 대응 |

### PointTransaction

| 필드 | 타입 | 의미 |
|---|---|---|
| transactionId | integer | 포인트 원장 ID; 웹훅 본문에서는 PortOne의 외부 시도 ID로 의미가 다름 |
| paymentId | integer | 일반 결제 내부 ID |
| refundId | integer(int64) 또는 null | 환불 ID; 원장에서는 원인 환불 ID |
| type | string | 포인트 거래 종류 |
| amount | integer | 포인트 원장에서는 부호 있는 값; 청구서에서는 청구 금액 |
| createdAt | string(date-time) | 생성 시각, ISO 8601 UTC |

### Grade

| 필드 | 타입 | 의미 |
|---|---|---|
| gradeId | integer | 멤버십 등급 ID |
| name | string | 이름 |
| minimumAmount | integer | 등급 최소 누적 금액 |
| earningRate | number | 적립률; 0.01 = 1% |

### GradeList

| 필드 | 타입 | 의미 |
|---|---|---|
| items | array | 목록 또는 하위 항목 |
| items[].gradeId | integer | 멤버십 등급 ID |
| items[].name | string | 이름 |
| items[].minimumAmount | integer | 등급 최소 누적 금액 |
| items[].earningRate | number | 적립률; 0.01 = 1% |

### Membership

| 필드 | 타입 | 의미 |
|---|---|---|
| grade | object | 현재 등급 |
| grade.gradeId | integer | 멤버십 등급 ID |
| grade.name | string | 이름 |
| grade.minimumAmount | integer | 등급 최소 누적 금액 |
| grade.earningRate | number | 적립률; 0.01 = 1% |
| cumulativeAmount | integer | 정책 기준 누적 결제 금액 |
| nextGrade | object | 다음 등급 정보; 최고 등급은 null |
| nextGrade.name | string | 이름 |
| nextGrade.minimumAmount | integer | 등급 최소 누적 금액 |
| nextGrade.remainingAmount | integer | 다음 등급까지 부족한 누적 금액 |
| gradeUpdatedAt | string(date-time) | 등급 갱신 시각 |

### SubscriptionPlan

| 필드 | 타입 | 의미 |
|---|---|---|
| planId | integer | 요금제 ID |
| name | string | 이름 |
| monthlyAmount | integer | 요금제 현재 월 청구액 |
| description | string 또는 null | 설명 |
| createdAt | string(date-time) | 생성 시각, ISO 8601 UTC |
| updatedAt | string(date-time) | 수정 시각, ISO 8601 UTC |

### PaymentMethod

| 필드 | 타입 | 의미 |
|---|---|---|
| paymentMethodId | integer | 등록된 결제 수단 내부 ID |
| cardCompany | string | 검증된 카드사명 |
| status | string | 리소스별 상태; 상태 코드 표 참고 |
| isDefault | boolean | 기본 결제 수단 여부 |
| createdAt | string(date-time) | 생성 시각, ISO 8601 UTC |
| updatedAt | string(date-time) | 수정 시각, ISO 8601 UTC |

### Subscription

| 필드 | 타입 | 의미 |
|---|---|---|
| subscriptionId | integer | 구독 ID |
| planId | integer | 요금제 ID |
| planName | string | 표시용 요금제 이름 |
| paymentMethodId | integer | 등록된 결제 수단 내부 ID |
| status | string | 리소스별 상태; 상태 코드 표 참고 |
| nextBillingDate | string(date) | KST 기준 다음 청구 날짜 |
| startedAt | string(date-time) | 구독 시작 시각 |
| cancelledAt | string(date-time) 또는 null | 구독 해지 시각 |
| initialInvoiceStatus | string | 첫 청구서의 상태를 조회해 만든 값; 별도 컬럼 아님 |
| createdAt | string(date-time) | 생성 시각, ISO 8601 UTC |
| updatedAt | string(date-time) | 수정 시각, ISO 8601 UTC |

### SubscriptionStart

| 필드 | 타입 | 의미 |
|---|---|---|
| subscriptionId | integer | 구독 ID |
| planId | integer | 요금제 ID |
| planName | string | 표시용 요금제 이름 |
| paymentMethodId | integer | 등록된 결제 수단 내부 ID |
| status | string | 리소스별 상태; 상태 코드 표 참고 |
| nextBillingDate | string(date) | KST 기준 다음 청구 날짜 |
| startedAt | string(date-time) | 구독 시작 시각 |
| cancelledAt | string(date-time) 또는 null | 구독 해지 시각 |
| initialInvoiceStatus | string | 첫 청구서의 상태를 조회해 만든 값; 별도 컬럼 아님 |
| createdAt | string(date-time) | 생성 시각, ISO 8601 UTC |
| updatedAt | string(date-time) | 수정 시각, ISO 8601 UTC |
| initialInvoice | object | 첫 청구서 표현 |
| initialInvoice.invoiceId | integer | 구독 청구서 ID |
| initialInvoice.subscriptionId | integer | 구독 ID |
| initialInvoice.periodStart | string(date) | 청구 기간 시작일 |
| initialInvoice.periodEnd | string(date) | 청구 기간 종료일 |
| initialInvoice.portonePaymentId | string | 서버가 발급한 외부 결제 식별자 |
| initialInvoice.amount | integer | 포인트 원장에서는 부호 있는 값; 청구서에서는 청구 금액 |
| initialInvoice.status | string | 리소스별 상태; 상태 코드 표 참고 |
| initialInvoice.paidAt | string(date-time) | 성공 시각, 대기·실패이면 null 가능 |
| initialInvoice.failureReason | string 또는 null | 민감 정보가 제거된 실패 사유 |
| initialInvoice.createdAt | string(date-time) | 생성 시각, ISO 8601 UTC |
| initialInvoice.updatedAt | string(date-time) | 수정 시각, ISO 8601 UTC |

### SubscriptionInvoice

| 필드 | 타입 | 의미 |
|---|---|---|
| invoiceId | integer | 구독 청구서 ID |
| subscriptionId | integer | 구독 ID |
| periodStart | string(date) | 청구 기간 시작일 |
| periodEnd | string(date) | 청구 기간 종료일 |
| portonePaymentId | string | 서버가 발급한 외부 결제 식별자 |
| amount | integer | 포인트 원장에서는 부호 있는 값; 청구서에서는 청구 금액 |
| status | string | 리소스별 상태; 상태 코드 표 참고 |
| paidAt | string(date-time) | 성공 시각, 대기·실패이면 null 가능 |
| failureReason | string 또는 null | 민감 정보가 제거된 실패 사유 |
| createdAt | string(date-time) | 생성 시각, ISO 8601 UTC |
| updatedAt | string(date-time) | 수정 시각, ISO 8601 UTC |

### 공통 nullable 규칙

- Payment.paidAt, SubscriptionInvoice.paidAt는 승인 전 null이다.
- Refund.pgCancelledAt, failureReason은 미확인·성공 여부에 따라 null일 수 있다. pgAmount=0은 외부 취소가 필요 없으므로 pgCancelConfirmed=true, pgCancelledAt=null이다.
- PointTransaction.paymentId, refundId는 ERD의 거래 타입 규칙에 따라 null일 수 있다. INITIAL_GRANT만 paymentId를 비울 수 있다.
- Membership.nextGrade는 최고 등급에서 null이다.
- Subscription.cancelledAt은 활성 상태에서 null이다. initialInvoiceStatus는 첫 청구서를 조회해 계산하며 별도 DB 컬럼이 아니다.

## 6. 상태 코드와 허용 전이

| 자원 | 상태 및 전이 |
|---|---|
| 상품 | ON_SALE / DISCONTINUED; 품절은 stock=0으로 계산 |
| 주문 | PENDING_PAYMENT → COMPLETED 또는 CANCELLED; COMPLETED → CANCELLED는 전액 환불 시만 |
| 결제 | PENDING → PAID 또는 FAILED; PAID → PARTIALLY_REFUNDED 또는 REFUNDED; PARTIALLY_REFUNDED → PARTIALLY_REFUNDED 또는 REFUNDED |
| 환불 | COMPLETED / FAILED; DB 선반영 단계의 COMPLETED는 외부 취소 최종 성공과 구분 |
| 웹훅 이벤트 | RECEIVED → COMPLETED / FAILED / IGNORED; 실패·미완료 이벤트의 재처리를 허용 |
| 포인트 거래 | USE, EARN, RESTORE, RECLAIM, INITIAL_GRANT |
| 결제 수단 | ACTIVE / DELETED / EXPIRED |
| 구독 | ACTIVE → CANCELLED; 미납 SUSPENDED 도입은 별도 결정 |
| 구독 청구서 | PENDING → SUCCEEDED 또는 FAILED; 결과 불명은 확인 전 PENDING |

도메인의 상태 전이를 서버가 통제한다. 일반 PATCH로 결제 PAID나 환불 COMPLETED를 임의 지정하는 API는 제공하지 않는다.

## 7. 멱등성·정합성 계약

### 7.1 어디에 어떤 키를 사용하는가

| 처리 | 구분 기준 | 범위 |
|---|---|---|
| 결제 확정 | 내부 paymentId + 외부 portonePaymentId, DB 상태 잠금 | 같은 결제의 중복 확정 |
| 웹훅 중복 | 검증한 webhook-id UNIQUE | 동일 이벤트 재전송 |
| 환불 요청 | paymentId + Idempotency-Key | 같은 결제에서 동일 환불 작업 재전송 |
| 포인트 반영 | 원인 결제·환불·거래 타입으로 만든 event_key UNIQUE | 원장 중복 반영 |
| 정기 청구 | subscriptionId + periodStart UNIQUE | 같은 기간 이중 청구 |

키를 저장하는 것만으로 외부 API까지 자동으로 정확히 한 번 실행되는 것은 아니다. 상태 확인, DB 제약, 잠금, 결과 재조회, 실패 후 복구 경로가 함께 필요하다.

### 7.2 환불 재전송 결정표

| 기존 키 상태 | 동일 본문 재전송 결과 | 처리 |
|---|---|---|
| 기록 없음 | 정상 생성 시 201 | 선검증·잠금·금액 계산·DB 반영·PG 취소 |
| COMPLETED이며 외부 취소 확인 또는 PG 0원 | 409 REFUND_ALREADY_PROCESSED | error.details에 기존 refundId와 statusUrl 제공; DB/PG 추가 변경 없음 |
| DB COMPLETED이나 PG 금액 양수이고 취소 미확인 | 409 REFUND_PROCESSING_OR_UNCONFIRMED | 기존 refundId 반환, 상태 확인 대상으로 유지 |
| FAILED | 409 REFUND_REQUIRES_RECONCILIATION | 기존 refundId·조회 URI·안전한 실패 정보 제공; 재고·포인트·PG 취소를 일반 POST에서 다시 적용하지 않음 |
| 같은 키에 다른 본문 | 409 IDEMPOTENCY_KEY_CONFLICT | 요청 거부 |

실패 기록에 PG 오류 종류를 구조적으로 남길 방법은 구현 시 확정해야 한다. 현재 ERD의 failure_reason 문자열만으로 오류 타입을 안정적으로 구분하기 어렵다면 pg_error_code/외부 처리 상태 컬럼을 추가하는 안을 검토한다.

동일 키·다른 본문은 기존 결과 상태와 관계없이 IDEMPOTENCY_KEY_CONFLICT다. 중복 POST의 409는 최초 PG 취소 시도의 502 REFUND_PG_CANCEL_FAILED 또는 503 REFUND_PG_CANCEL_UNCONFIRMED와 구분한다. 중복 거부도 추가 금액·수량 변경이 없으므로 멱등성을 유지한다.

최초 환불 실행에서 PG 취소가 실패한 응답 예시 (HTTP 502; 같은 키 재전송은 위 표의 409):

```json
{
  "success": false,
  "error": {
    "code": "REFUND_PG_CANCEL_FAILED",
    "message": "내부 환불 반영은 끝났지만 카드 취소를 확인하지 못했습니다.",
    "details": {
      "refundId": 601,
      "status": "FAILED",
      "dbApplied": true,
      "statusUrl": "/api/refunds/601",
      "automaticRetryAllowed": false
    }
  },
  "timestamp": "2026-11-26T12:00:00Z"
}
```

### 7.3 금액 예시

30,000원 주문에서 포인트 10,000P + PG 20,000원을 결제하면 기본 적립은 200P다. 절반인 15,000원 환불은 포인트 5,000P 반환 + PG 10,000원 환불 + 적립 100P 회수다. 포인트 잔액 증가는 4,900P다. 마지막 환불은 수단별 잔여 금액과 아직 회수하지 않은 적립액을 사용해 누적 내림 오차를 보정한다.

적립분 회수로 잔액이 음수가 되는 것은 허용하며 PG 환불액을 줄이지 않는다. 포인트 전액 결제의 적립·회수는 0이므로 PG 금액으로 나누지 않는다.

### 7.4 재고와 장바구니

주문 생성 때 재고를 차감한다. 결제 완료 때 다시 차감하지 않는다. 결제 실패·결제 전 취소·환불은 해당 범위만큼 정확히 한 번 복구한다. 장바구니는 결제 완료 때 주문에 사용한 원본 항목만 행 전체를 삭제하고, 주문하지 않은 다른 항목은 유지한다 (2026-12-01 확정). 같은 원본 항목의 수량을 결제 대기 중 변경했어도 전체 삭제하며, 주문 수량만 차감하지 않는다. 주문서의 상품·수량·금액 스냅샷은 장바구니 변경으로 바뀌지 않는다. 원본 항목을 이미 삭제했다면 정리를 위해 다시 생성하지 않는다. 주문 상품의 source_cart_item_id에 원본 cartItemId를 논리 참조로 보존하고 물리 FK는 두지 않는다 (2026-12-01 확정). 삭제 대상은 해당 회원의 원본 ID 항목으로 한정하며, 같은 상품이라도 삭제 후 새 ID로 담은 항목은 유지한다. 이 컬럼은 내부 정리용이며 소비자 요청 필드로 추가하지 않는다. 기존 ERD V1·V2 PNG 반영과 동시 변경의 잠금·트랜잭션 설계는 아직 남아 있다.

## 8. 외부 PortOne 호출과 내부 API의 구분

| 작업 | 호출 주체 | 대상 |
|---|---|---|
| 주문 생성 | 클라이언트 | 우리 POST /orders |
| 카드 결제창 | 클라이언트 | PortOne 브라우저 SDK |
| 결제 정보 조회·취소 | 우리 서버 | PortOne REST API V2 |
| 결제 확정 요청 | 클라이언트 | 우리 POST /payments/{id}/confirmations |
| 웹훅 | PortOne | 우리 POST /webhooks/portone |
| 빌링키 발급 | 클라이언트 | PortOne SDK; 구독 전용 토스페이먼츠 채널 |
| 빌링키 등록 | 클라이언트 | 우리 POST /payment-methods |
| 빌링키 청구 | 우리 서버 | PortOne REST API V2 |

카드 결제는 과제의 KG이니시스 채널을 사용한다. 구독 빌링키는 과제의 토스페이먼츠 채널을 별도로 사용한다. storeId·channelKey 같은 공개 식별자와 API Secret·Webhook Secret을 구분한다. 후자는 서버 환경 변수로 관리한다.

## 9. 정기 결제 스케줄러 (외부 REST API 아님)

1. 매일 00:00 Asia/Seoul 기준 실행한다.
2. status=ACTIVE AND nextBillingDate <= 오늘인 구독을 조회한다. 첫 청구 미확인 구독은 정상 이용 구독으로 무조건 청구하지 않고 우선 원래 청구 결과를 확인하는 정책이 필요하다.
3. 청구 기간은 실행일이 아닌 저장된 nextBillingDate를 기준으로 계산한다.
4. TX ①에서 청구서 PENDING을 INSERT한다. UNIQUE(subscription_id, period_start) 충돌 시 기존 상태를 조회한다.
5. 이미 성공이면 이중 청구하지 않는다. 대기이면 기존 portonePaymentId를 PortOne에서 재조회한다. 실패 재시도 정책은 별도로 확정한다.
6. 외부 빌링키 결제는 TX 밖에서 수행한다. 성공하면 TX ②에서 청구서와 다음 청구일을 함께 갱신한다.
7. 정기 청구 거절 시 청구서 FAILED를 남기고 미납 정책으로 후속 처리한다. 첫 결제 실패의 구독 정리와 구분한다.
8. 말일 청구·누락된 여러 달의 처리·작업 중단·청구와 해지 경쟁은 테스트할 정책으로 명시한다.

## 10. ERD와 API 매핑

| ERD 컬럼 | API 입력·출력 |
|---|---|
| members.point_balance | Member.pointBalance / PointBalance.balance |
| orders.used_points | Order.usedPoints / 주문 생성 usedPoints |
| payments.id | Payment.paymentId; 결제 상세·확정 경로 변수 |
| payments.portone_payment_id | portonePaymentId; 웹훅 data.paymentId와 동일한 외부 식별자 |
| payments.point_amount / pg_amount | Payment.pointAmount / pgAmount |
| payments.earned_points | Payment.earnedPoints |
| refunds.request_key | 요청 헤더 Idempotency-Key; 일반 응답에서는 생략 |
| refunds.reclaimed_points | Refund.reclaimedPoints |
| refunds.pg_cancelled_at | Refund.pgCancelledAt; pgCancelConfirmed 파생 |
| point_transactions.event_key | 내부 중복 방지 키; 일반 응답에서는 생략 |
| point_transactions.refund_id | PointTransaction.refundId |
| payment_methods.billing_key | 등록 입력 billingKey; 일반 응답·로그에서는 제외 |
| subscription_invoices.period_start | periodStart; 같은 기간 고유성 기준 |

API의 lineAmount, outOfStock, refundableQuantity, initialInvoiceStatus 같은 파생값은 반드시 같은 이름의 DB 컬럼을 추가하라는 뜻이 아니다.

## 11. 구현 전에 확정할 제안·미해결 사항

- [x] URL은 버전 구분 없이 /api 사용; DTO 필드명과 성공·실패 응답 필드 구조는 현재 명세대로 채택 (2026-12-01).
- [x] 204 및 웹훅 정상 200은 응답 본문 없이 반환한다 (2026-12-01).
- [x] 오류 코드·HTTP 상태 채택, 2.5절 공통 오류 이름 정의 및 중복 환불 409 계약을 BUSINESS_RULES.md와 동기화했다 (2026-12-01). 구현·테스트 완료를 의미하지 않는다.
- [x] 페이지 정책 채택: page 기본 1, size 기본 20·최대 100, 잘못된 범위 400, 빈 결과·범위 초과 페이지 200, 내부 page - 1 변환 및 정렬 동률 ID 기준 (2026-12-01; 2.6절).
- [x] Access Token 유효기간 3600초(1시간) 채택. Refresh Token은 추후 별도 설계하며 도입 시 유효기간을 재검토한다 (2026-12-01).
- [x] 가입 비밀번호는 8~64자, BCrypt 사용 시 UTF-8 기준 72바이트 이하로 검증한다 (2026-12-01).
- [x] 전화번호는 010-1234-5678 형태의 국내 휴대폰 번호·최대 20자로 검증하며 하이픈 없는 입력은 400 INVALID_INPUT_VALUE로 거부한다 (2026-12-01).
- [x] 카테고리는 LIVING(생활용품), FOOD(식품), FASHION(패션), ELECTRONICS(전자제품) 네 가지를 채택했다 (2026-12-01).
- [x] 결제 완료 시 주문에 사용한 원본 장바구니 항목은 수량 변경 여부와 관계없이 행 전체 삭제; 주문 외 항목은 유지한다 (2026-12-01; 7.4절).
- [x] 주문 상품에 원본 cartItemId를 보존한다. order_items의 source_cart_item_id는 삭제 후에도 유지하는 논리 참조이며 물리 FK를 두지 않는다. 결제 완료 시 해당 회원의 원본 ID 항목만 삭제하고, 같은 상품을 새 ID로 다시 담은 항목은 유지한다 (2026-12-01).
- [ ] ERD V1·V2 그림에 order_items.source_cart_item_id 논리 참조를 반영하고, 장바구니 정리와 동시 변경의 잠금·트랜잭션 처리를 설계한다.
- [ ] 결제 전 취소와 뒤늦은 승인에 대한 PAY-02 우선순위의 구현: 잠금·보상 작업 식별자·중복 방지·결과 영속화·재확인
- [ ] 환불 키의 클라이언트 생성·보관·재사용 계약과 동일 요청 비교
- [ ] PG 취소 실패와 결과 불명을 안정적으로 구분할 상태·오류 코드 저장
- [ ] 서버 중단·외부 결과 불명의 재조회와 운영 후속 정합화
- [ ] 멤버십 누적 기준 및 구독 청구의 등급·포인트 반영 여부
- [ ] 회원별 기본 결제 수단 최대 한 개, 동일 요금제 중복 활성 구독 금지의 DB 강제 방식
- [ ] 빌링키 발급 요청과 로그인 회원의 안전한 귀속 검증
- [ ] 첫 청구 미확인, 정기 미납, 청구 중 해지, 말일 청구, 실패 재시도 정책

아직 검토 중인 정책을 구현 완료나 운영 수준 보장으로 표현하지 않는다. 정책을 확정할 때 ERD·흐름도·PROJECT_CONTEXT.md도 함께 맞춘다.

## 12. 구현 후 확인할 시나리오

| 영역 | 확인할 내용 |
|---|---|
| 인증 | 토큰 없음·만료·위조 401, 타인 자원 403 |
| 상품 | 3종 정렬·복합 필터·빈 페이지·가격 범위 오류 |
| 장바구니 | 재담기 합산·합산 재고 초과·최종 수량 PATCH·반복 DELETE |
| 주문 | 일부 상품 재고 부족 시 전체 롤백·가격 스냅샷·재고 선차감 한 번 |
| 결제 | 카드 단독·복합·포인트 전액·금액 불일치·확정 시 포인트 부족 |
| 취소 후 지연 승인 | CANCELLED+FAILED에서 승인 도착 시 보상 우선, 동시/중복 요청의 취소 한 번, 조회 불명·보상 미확인 503, 전액 환불 완료 건 제외 |
| 환불 가능 수량 | PENDING·FAILED·REFUNDED는 0, PAID·PARTIALLY_REFUNDED는 잔여 수량, 실행 시 재검증 |
| 빌링키 재등록 | ACTIVE 동일 키 200, DELETED 동일 키 409, EXPIRED 동일 키 409, 삭제된 키 UNIQUE 유지, 새 유효 키 등록 |
| 중복 | 웹훅 선착·확정 선착·동시 요청·중복 이벤트가 한 번만 반영 |
| 환불 | 동일 키 최종 완료 409 REFUND_ALREADY_PROCESSED·진행/미확인 409 REFUND_PROCESSING_OR_UNCONFIRMED·실패 409 REFUND_REQUIRES_RECONCILIATION·다른 본문 충돌·동시 수량 초과·마지막 내림 오차 |
| 외부 실패 | PG 성공 후 DB 실패·취소 타임아웃·PG 취소 실패 후 DB 중복 반영 방지 |
| 포인트 | 원장 합계와 잔액 일치·환불 회수로 음수 허용 |
| 구독 | 첫 성공·확정 실패·결과 불명·중복 기간 청구·말일·해지 후 제외 |

이 문서는 엔드포인트·JSON 예시·합계 산술·범위·메서드 계약의 정합성을 검사한 설계 문서다. 실제 서버 호출, Spring 애플리케이션 실행, DB 트랜잭션과 외부 API 통합 테스트는 수행하지 않았다.

## 13. 프로젝트에 반영하기

권장 위치는 docs/API_SPEC.md다. PROJECT_CONTEXT.md의 설계 진행 상황에는 아래처럼 기록할 수 있다.

> ERD V1·V2 기반 REST API 명세를 작성하고 문서 개정 1.1을 반영했다. 필수 23개, 도전 추가 14개로 총 37개이며 URL은 /api을 유지한다. 취소 후 지연 승인 보상 우선순위, 상태별 환불 가능 수량, 삭제·만료 빌링키 재등록 거부 및 공개 조회 ID 설명을 보완했다. 문서와 JSON 예시를 검증했으며 실제 서버 구현·통합 테스트는 수행하지 않았다.

이 안내는 진행 상황 수정 제안이며 실제 프로젝트 파일을 변경하거나 Git 작업을 수행했다는 뜻이 아니다.

## 14. 근거와 참고 문서

1. [Spring 5기 커머스 결제 시스템 과제](https://app.notion.com/p/Spring-5-CH-4-1-41c6c05532ae80dda084c14dd369549f) — 기능 범위, 정합성·환불 정책. URL·DTO 형식은 팀 설계 영역.
2. [RFC 9110 HTTP Semantics](https://www.rfc-editor.org/rfc/rfc9110.html) — 메서드와 HTTP 상태 의미.
3. [RFC 5789 PATCH](https://www.rfc-editor.org/rfc/rfc5789.html) — 부분 수정과 원자적 적용.
4. [RFC 7396 JSON Merge Patch](https://www.rfc-editor.org/rfc/rfc7396.html) — PATCH 미디어 타입과 필드 변경 방식.
5. [PortOne V2 결제 연동](https://developers.portone.io/opi/ko/integration/start/v2/readme) — 외부 결제 흐름.
6. [PortOne V2 웹훅](https://developers.portone.io/opi/ko/integration/webhook/readme-v2?v=v2) — 이벤트 스키마, 서명 검증, 원본 본문 처리.
7. [Standard Webhooks](https://github.com/standard-webhooks/standard-webhooks/blob/main/spec/standard-webhooks.md) — 웹훅 서명 헤더.
8. [PortOne V2 결제취소·환불](https://developers.portone.io/opi/ko/integration/cancel/v2/readme?v=v2) — 외부 취소 연동.
9. [Spring Security Password Storage](https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html) — 비밀번호 단방향 해시.

공식 문서는 HTTP·외부 서비스의 근거이며, 이 문서의 서비스별 경로·오류 코드·정책 제안까지 공식 표준이 정해 준다는 의미는 아니다.

## 15. 문서 개정 1.1 반영 내용

- 결제 전 취소된 주문의 외부 승인 확인·보상 처리를 일반 FAILED 거부보다 먼저 적용한다. 클라이언트 409와 웹훅 200/503의 계약을 구분했다.
- 결제 대기·실패·전액 환불 상태의 refundableQuantity는 0으로 정의하고 주문 생성·취소 예시와 모델 사전을 맞췄다.
- 동일 빌링키 재등록은 ACTIVE만 200이며 DELETED·EXPIRED는 409다. 삭제는 로컬 소프트 삭제로 한정하고 외부 폐기와 구분했다.
- 공개 상품·요금제 상세 ID에서 소유권 확인 문구를 제거했다.
- 엔드포인트 수·경로와 ERD V1/V2 기능 구분은 유지한다. 보상 결과 영속화 등 ERD 상세 보완이 필요한 항목을 구현 완료로 기록하지 않는다.

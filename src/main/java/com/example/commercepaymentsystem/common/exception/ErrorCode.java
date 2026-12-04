package com.example.commercepaymentsystem.common.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/**
 * 오류의 HTTP 상태와 사용자용 메시지를 정의한다.
 * enum 이름은 응답의 code에 사용하며, 코드 정의만으로 예외 처리기가 등록되지는 않는다.
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // common
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "요청 형식이 올바르지 않습니다."),
    INVALID_INPUT_VALUE(HttpStatus.BAD_REQUEST, "입력값을 확인해주세요"),
    INVALID_REQUEST_BODY(HttpStatus.BAD_REQUEST,  "요청 본문 형식이 올바르지 않습니다."),
    MISSING_REQUEST_VALUE(HttpStatus.BAD_REQUEST,  "필수 요청값이 누락되었습니다."),
    INVALID_SORT(HttpStatus.BAD_REQUEST, "허용되지 않은 정렬 값입니다."),
    URL_NOT_FOUND(HttpStatus.NOT_FOUND,  "요청한 주소를 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 HTTP 메서드입니다."),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "지원하지 않는 콘텐츠 형식입니다."),
    CONCURRENT_UPDATE_CONFLICT(HttpStatus.CONFLICT, "다른 요청에 의해 데이터가 변경되었습니다. 다시 시도해주세요."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 에러"),

    // Member
    EMAIL_ALREADY_EXISTS(HttpStatus.CONFLICT, "중복된 이메일입니다."),

    // 인증 및 권한
    AUTHENTICATION_REQUIRED(HttpStatus.UNAUTHORIZED, "인증이 필요합니다."),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않은 토큰입니다."),
    TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "토큰이 만료되었습니다."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다."),
    RESOURCE_FORBIDDEN(HttpStatus.FORBIDDEN, "해당 자원에 접근할 권한이 없습니다."),

    // 상품
    INVALID_PRICE_RANGE(HttpStatus.BAD_REQUEST, "최소 가격은 최대 가격보다 클 수 없습니다."),
    PRODUCT_NOT_FOUND(HttpStatus.NOT_FOUND, "상품을 찾을 수 없습니다."),
    PRODUCT_NOT_ON_SALE(HttpStatus.CONFLICT, "판매 중인 상품이 아닙니다."),
    INSUFFICIENT_STOCK(HttpStatus.CONFLICT, "상품 재고가 부족합니다."),

    // 장바구니
    CART_ITEM_NOT_FOUND(HttpStatus.NOT_FOUND, "장바구니 항목을 찾을 수 없습니다."),
    CART_EMPTY(HttpStatus.CONFLICT, "선택한 장바구니 항목이 없습니다."),

    // 포인트
    INSUFFICIENT_POINTS(HttpStatus.CONFLICT, "사용 가능한 포인트가 부족합니다."),
    INVALID_POINT_AMOUNT(HttpStatus.BAD_REQUEST, "사용 포인트는 0 이상이며 주문 총액 이하여야 합니다."),

    // 주문
    ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, "주문을 찾을 수 없습니다."),
    ORDER_ALREADY_PAID(HttpStatus.CONFLICT, "이미 결제된 주문입니다. 환불 기능을 이용해주세요."),
    ORDER_CANCELLED(HttpStatus.CONFLICT, "취소된 주문입니다."),
    ORDER_ITEM_NOT_FOUND(HttpStatus.NOT_FOUND, "주문 상품을 찾을 수 없습니다."),
    ORDER_ITEM_PAYMENT_MISMATCH(HttpStatus.CONFLICT, "해당 결제의 주문 상품이 아닙니다."),

    // 결제
    PAYMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "결제를 찾을 수 없습니다."),
    PAYMENT_ID_MISMATCH(HttpStatus.CONFLICT, "결제 식별자가 일치하지 않습니다."),
    PAYMENT_NOT_PAID(HttpStatus.CONFLICT, "아직 승인되지 않은 결제입니다."),
    PAYMENT_FAILED(HttpStatus.CONFLICT, "실패한 결제입니다."),
    PAYMENT_AMOUNT_MISMATCH(HttpStatus.CONFLICT, "결제 승인 금액이 주문의 결제 금액과 일치하지 않습니다."),
    PAYMENT_VERIFICATION_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "현재 결제 결과를 확인할 수 없습니다."),
    PAYMENT_COMPENSATION_UNCONFIRMED(HttpStatus.SERVICE_UNAVAILABLE, "결제 보상 취소 결과가 확인되지 않았습니다."),
    PAYMENT_NOT_REFUNDABLE(HttpStatus.CONFLICT, "환불할 수 없는 결제 상태입니다."),

    // 멱등 키
    IDEMPOTENCY_KEY_REQUIRED(HttpStatus.BAD_REQUEST, "올바른 형식의 멱등 키가 필요합니다."),
    IDEMPOTENCY_KEY_CONFLICT(HttpStatus.CONFLICT, "이미 다른 요청에 사용된 멱등 키입니다."),

    // 환불
    REFUND_NOT_FOUND(HttpStatus.NOT_FOUND, "환불을 찾을 수 없습니다."),
    REFUND_QUANTITY_EXCEEDED(HttpStatus.CONFLICT, "환불 가능한 수량을 초과했습니다."),
    REFUND_ALREADY_PROCESSED(HttpStatus.CONFLICT, "이미 완료된 환불 요청입니다. 기존 환불 정보를 확인해주세요."),
    REFUND_PROCESSING_OR_UNCONFIRMED(HttpStatus.CONFLICT, "환불 처리 중이거나 외부 취소 결과가 확인되지 않았습니다."),
    REFUND_REQUIRES_RECONCILIATION(HttpStatus.CONFLICT, "환불의 외부 취소 실패로 후속 정합성 확인이 필요합니다."),
    REFUND_PG_CANCEL_FAILED(HttpStatus.BAD_GATEWAY, "외부 결제 취소에 실패했습니다. 환불 상태를 확인해주세요."),
    REFUND_PG_CANCEL_UNCONFIRMED(HttpStatus.SERVICE_UNAVAILABLE, "외부 결제 취소 결과가 확인되지 않았습니다."),

    // 웹훅
    INVALID_WEBHOOK(HttpStatus.BAD_REQUEST, "웹훅 본문 또는 서명 검증 정보가 올바르지 않습니다."),
    WEBHOOK_PROCESSING_FAILED(HttpStatus.SERVICE_UNAVAILABLE, "일시적인 오류로 웹훅 처리를 완료하지 못했습니다."),

    // 요금제 및 결제 수단
    PLAN_NOT_FOUND(HttpStatus.NOT_FOUND, "요금제를 찾을 수 없습니다."),
    BILLING_KEY_CONFLICT(HttpStatus.CONFLICT, "이미 등록되어 사용할 수 없는 빌링키입니다."),
    INVALID_BILLING_KEY(HttpStatus.BAD_REQUEST, "사용할 수 없는 빌링키입니다."),
    BILLING_KEY_VERIFICATION_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "현재 빌링키를 확인할 수 없습니다."),
    PAYMENT_METHOD_NOT_FOUND(HttpStatus.NOT_FOUND, "결제 수단을 찾을 수 없습니다."),
    PAYMENT_METHOD_DELETED(HttpStatus.CONFLICT, "이미 삭제된 결제 수단입니다."),
    PAYMENT_METHOD_NOT_ACTIVE(HttpStatus.CONFLICT, "사용 가능한 상태의 결제 수단이 아닙니다."),
    PAYMENT_METHOD_IN_USE(HttpStatus.CONFLICT, "활성 구독에서 사용 중인 결제 수단입니다."),

    // 구독
    SUBSCRIPTION_NOT_FOUND(HttpStatus.NOT_FOUND, "구독을 찾을 수 없습니다."),
    SUBSCRIPTION_ALREADY_ACTIVE(HttpStatus.CONFLICT, "이미 활성 구독이 존재하는 요금제입니다."),
    INITIAL_PAYMENT_FAILED(HttpStatus.CONFLICT, "구독의 첫 결제가 실패했습니다."),
    INITIAL_PAYMENT_UNCONFIRMED(HttpStatus.SERVICE_UNAVAILABLE, "구독의 첫 결제 결과가 확인되지 않았습니다.");

    private final HttpStatus status;
    private final String message;

}

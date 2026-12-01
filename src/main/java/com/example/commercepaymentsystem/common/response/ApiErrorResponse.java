package com.example.commercepaymentsystem.common.response;

import lombok.Getter;

import java.time.Instant;

/**
 * 실패 응답의 바깥 구조. 성공 응답의 data 대신 error를 제공한다.
 * HTTP 상태는 이 객체가 아니라 ResponseEntity에서 별도로 지정한다.
 */
@Getter
public class ApiErrorResponse {

    private final boolean success;
    private final ErrorDetail error;
    private final Instant timestamp;

    private ApiErrorResponse(boolean success, ErrorDetail error, Instant timestamp) {
        this.success = success;
        this.error = error;
        this.timestamp = timestamp;
    }

    public static ApiErrorResponse fail(ErrorDetail error) {
        return new ApiErrorResponse(false, error, Instant.now());
    }
}

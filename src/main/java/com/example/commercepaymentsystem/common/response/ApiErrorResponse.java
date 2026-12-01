package com.example.commercepaymentsystem.common.response;

import lombok.Getter;

import java.time.Instant;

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

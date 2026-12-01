package com.example.commercepaymentsystem.common.response;

import lombok.Getter;

import java.time.Instant;

@Getter
public class ApiResponse<T> {

    private final boolean success;
    private final T data;
    private final Instant timestamp;

    private ApiResponse(boolean success, T data, Instant timestamp) {
        this.success = success;
        this.data = data;
        this.timestamp = timestamp;
    }

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, data, Instant.now());
    }
}

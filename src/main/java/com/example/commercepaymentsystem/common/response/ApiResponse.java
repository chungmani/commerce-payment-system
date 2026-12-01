package com.example.commercepaymentsystem.common.response;

import lombok.Getter;

import java.time.Instant;

/**
 * 정상 처리 결과를 담는 공통 응답. T는 API별 응답 데이터의 타입이다.
 * 본문이 없는 204와 웹훅 정상 200에는 이 응답을 사용하지 않는다.
 */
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

    // static 메서드의 T는 클래스의 T와 별개로 선언하며, 전달받은 데이터 타입을 반환값까지 유지한다.
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, data, Instant.now());
    }
}

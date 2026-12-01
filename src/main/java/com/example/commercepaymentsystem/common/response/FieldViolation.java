package com.example.commercepaymentsystem.common.response;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 입력 검증에 실패한 필드와 이유를 표현한다.
 * 비밀번호 등 입력 원문이 응답에 노출되지 않도록 거부된 값 자체는 담지 않는다.
 */
@Getter
@RequiredArgsConstructor
public class FieldViolation {

    private final String field;
    private final String reason;
}

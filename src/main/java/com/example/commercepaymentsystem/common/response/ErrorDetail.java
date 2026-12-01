package com.example.commercepaymentsystem.common.response;

import com.example.commercepaymentsystem.common.exception.ErrorCode;
import lombok.Getter;

@Getter
public class ErrorDetail {

    private final String code;
    private final String message;
    private final Object details;

    public ErrorDetail(ErrorCode errorCode, Object details) {
        this.code = errorCode.name();
        this.message = errorCode.getMessage();
        this.details = details;
    }
}

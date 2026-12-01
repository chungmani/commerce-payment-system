package com.example.commercepaymentsystem.common.exception;

import lombok.Getter;

/**
 * 업무 실패의 오류 코드와 선택적인 상세 정보를 예외 처리기까지 전달한다.
 * 응답 객체 생성과 HTTP 상태 지정은 전역 예외 처리기가 담당한다.
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;
    private final Object details;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
        this.details = null;
    }

    public BusinessException(ErrorCode errorCode, Object details) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
        this.details = details;
    }
}

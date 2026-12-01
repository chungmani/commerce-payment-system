package com.example.commercepaymentsystem.common.response;

import com.example.commercepaymentsystem.common.exception.ErrorCode;
import lombok.Getter;

/**
 * 클라이언트가 오류를 구분할 코드와 사용자용 메시지, 추가 정보를 담는다.
 * details는 오류마다 구조가 달라 Object로 받으며, 추가 정보가 없으면 null이다.
 * details에 담는 Map이나 DTO에도 비밀번호·토큰·내부 예외 원문을 포함하지 않는다.
 */
@Getter
public class ErrorDetail {

    private final String code;
    private final String message;
    private final Object details;

    public ErrorDetail(ErrorCode errorCode, Object details) {
        // enum 이름이 외부 오류 코드가 되므로 이름 변경 시 API 계약도 함께 확인해야 한다.
        this.code = errorCode.name();
        this.message = errorCode.getMessage();
        this.details = details;
    }
}

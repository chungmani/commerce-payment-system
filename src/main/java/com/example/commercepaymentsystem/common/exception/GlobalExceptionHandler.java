package com.example.commercepaymentsystem.common.exception;

import com.example.commercepaymentsystem.common.response.ApiErrorResponse;
import com.example.commercepaymentsystem.common.response.ErrorDetail;
import com.example.commercepaymentsystem.common.response.FieldViolation;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 업무 예외, 요청 DTO의 필드 검증 실패, 요청 본문 해석 실패를 공통 실패 응답으로 변환한다.
 * Security 필터 단계의 인증·인가 오류는 별도 처리 경계가 필요하다.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 업무 실패 시 전달된 코드와 상세 정보를 사용하고 성공 응답으로 감싸지 않는다.
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiErrorResponse> businessExceptionHandler(BusinessException e) {
        ErrorCode errorCode = e.getErrorCode();
        ErrorDetail error = new ErrorDetail(errorCode, e.getDetails());

        return ResponseEntity.status(errorCode.getStatus())
                .body(ApiErrorResponse.fail(error));
    }

    // 일반적인 @RequestBody @Valid 검증 실패를 처리한다. 잘못된 JSON 파싱 오류와는 구분한다.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> methodArgumentNotValidExceptionHandler(MethodArgumentNotValidException e) {
        ErrorCode errorCode = ErrorCode.INVALID_INPUT_VALUE;
        
        List<FieldViolation> violations = new ArrayList<>();

        // Spring의 필드 오류를 응답 전용 DTO로 변환하고, 거부된 입력값은 포함하지 않는다.
        for (FieldError fieldError : e.getBindingResult().getFieldErrors()) {
            String field = fieldError.getField();
            String reason = fieldError.getDefaultMessage();
            FieldViolation violation = new FieldViolation(field, reason);
            violations.add(violation);
        }

        // 목록을 바로 넣지 않고 감싸서 명세의 details.violations 구조를 유지한다.
        ErrorDetail error = new ErrorDetail(errorCode, Map.of("violations", violations));

        return ResponseEntity.status(errorCode.getStatus())
                .body(ApiErrorResponse.fail(error));
    }

    // JSON 문법 오류나 본문 필드 타입 불일치 등 DTO 변환 단계의 실패를 처리
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> httpMessageNotReadableExceptionHandler(HttpMessageNotReadableException e) {
        ErrorCode errorCode = ErrorCode.INVALID_REQUEST_BODY;
        ErrorDetail error = new ErrorDetail(errorCode, null);

        return ResponseEntity.status(errorCode.getStatus())
                .body(ApiErrorResponse.fail(error));
    }

    // 필수 쿼리 파라미터 누락 처리
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiErrorResponse> missingServletRequestParameterExceptionHandler(MissingServletRequestParameterException e) {
        ErrorCode errorCode = ErrorCode.MISSING_REQUEST_VALUE;
        ErrorDetail error = new ErrorDetail(errorCode, null);

        return ResponseEntity.status(errorCode.getStatus())
                .body(ApiErrorResponse.fail(error));
    }

}

package com.example.commercepaymentsystem.common.exception;

import com.example.commercepaymentsystem.common.response.ApiErrorResponse;
import com.example.commercepaymentsystem.common.response.ErrorDetail;
import com.example.commercepaymentsystem.common.response.FieldViolation;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiErrorResponse> businessExceptionHandler(BusinessException e) {
        ErrorCode errorCode = e.getErrorCode();
        ErrorDetail error = new ErrorDetail(errorCode, e.getDetails());

        return ResponseEntity.status(errorCode.getStatus())
                .body(ApiErrorResponse.fail(error));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> methodArgumentNotValidExceptionHandler(MethodArgumentNotValidException e) {
        ErrorCode errorCode = ErrorCode.INVALID_INPUT_VALUE;
        
        List<FieldViolation> violations = new ArrayList<>();

        for (FieldError fieldError : e.getBindingResult().getFieldErrors()) {
            String field = fieldError.getField();
            String reason = fieldError.getDefaultMessage();
            FieldViolation violation = new FieldViolation(field, reason);
            violations.add(violation);
        }

        ErrorDetail error = new ErrorDetail(errorCode, Map.of("violations", violations));

        return ResponseEntity.status(errorCode.getStatus())
                .body(ApiErrorResponse.fail(error));
    }
}

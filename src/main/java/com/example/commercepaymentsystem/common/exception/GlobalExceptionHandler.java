package com.example.commercepaymentsystem.common.exception;

import com.example.commercepaymentsystem.common.response.ApiErrorResponse;
import com.example.commercepaymentsystem.common.response.ErrorDetail;
import com.example.commercepaymentsystem.common.response.FieldViolation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 업무 예외, 요청 DTO의 필드 검증 실패, 요청 본문 해석 실패를 공통 실패 응답으로 변환한다.
 * Security 필터 단계의 인증·인가 오류는 별도 처리 경계가 필요하다.
 */
@Slf4j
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

    // 경로·쿼리 파라미터의 타입 변환 실패 처리
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> methodArgumentTypeMismatchExceptionHandler(MethodArgumentTypeMismatchException e) {
        ErrorCode errorCode = ErrorCode.INVALID_INPUT_VALUE;
        ErrorDetail error = new ErrorDetail(errorCode, null);

        return ResponseEntity.status(errorCode.getStatus())
                .body(ApiErrorResponse.fail(error));
    }

    // 지원하지 않는 HTTP 메서드 요청 처리
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> httpRequestMethodNotSupportedExceptionHandler(HttpRequestMethodNotSupportedException e) {
        ErrorCode errorCode = ErrorCode.METHOD_NOT_ALLOWED;
        ErrorDetail error = new ErrorDetail(errorCode, null);

        // 요청한 메서드가 아니라 해당 경로에서 허용하는 메서드 목록을 가져온다.
        Set<HttpMethod> supportedMethods = e.getSupportedHttpMethods();
        // 상태·헤더를 먼저 설정하고 마지막에 본문을 담기 위해 빌더를 변수로 보관한다.
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(errorCode.getStatus());

        // 지원 메서드 정보가 있을 때 배열로 변환해 Allow 헤더에 넣는다.
        if (supportedMethods != null) {
            builder.allow(supportedMethods.toArray(HttpMethod[]::new));
        }

        // 설정한 405 상태와 Allow 헤더에 공통 실패 응답 본문을 더해 반환한다.
        return builder.body(ApiErrorResponse.fail(error));
    }

    // 지원하지 않는 Content-Type 요청 처리
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> httpMediaTypeNotSupportedExceptionHandler(HttpMediaTypeNotSupportedException e) {
        ErrorCode errorCode = ErrorCode.UNSUPPORTED_MEDIA_TYPE;
        ErrorDetail error = new ErrorDetail(errorCode, null);

        return ResponseEntity.status(errorCode.getStatus())
                .body(ApiErrorResponse.fail(error));
    }

    // 요청 경로에 대응하는 핸들러가 없는 경우 처리
    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ApiErrorResponse> noHandlerFoundExceptionHandler(NoHandlerFoundException e) {
        ErrorCode errorCode = ErrorCode.URL_NOT_FOUND;
        ErrorDetail error = new ErrorDetail(errorCode, null);

        return ResponseEntity.status(errorCode.getStatus())
                .body(ApiErrorResponse.fail(error));
    }

    // 정적 리소스 처리 경로에서 요청한 리소스를 찾지 못한 경우 처리
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiErrorResponse> noResourceFoundExceptionHandler(NoResourceFoundException e) {
        ErrorCode errorCode = ErrorCode.URL_NOT_FOUND;
        ErrorDetail error = new ErrorDetail(errorCode, null);

        return ResponseEntity.status(errorCode.getStatus())
                .body(ApiErrorResponse.fail(error));
    }

    // 별도 처리되지 않은 예외를 공통 500 응답으로 변환
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> exceptionHandler(Exception e) {
        ErrorCode errorCode = ErrorCode.INTERNAL_SERVER_ERROR;
        ErrorDetail error = new ErrorDetail(errorCode, null);

        log.error("예상하지 못한 서버 오류가 발생했습니다.", e);

        return ResponseEntity.status(errorCode.getStatus())
                .body(ApiErrorResponse.fail(error));
    }

    // 필수 요청 헤더 누락 처리
    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ApiErrorResponse> missingRequestHeaderExceptionHandler(MissingRequestHeaderException e) {
        ErrorCode errorCode = ErrorCode.MISSING_REQUEST_VALUE;
        ErrorDetail error = new ErrorDetail(errorCode, null);

        return ResponseEntity.status(errorCode.getStatus())
                .body(ApiErrorResponse.fail(error));
    }

}

package com.example.commercepaymentsystem.common.exception;

import com.example.commercepaymentsystem.common.response.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.servlet.resource.ResourceHttpRequestHandler;

import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.handler;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = standaloneSetup(new TestController())  // 요청 받을 테스트용 컨트롤러
                .setControllerAdvice(new GlobalExceptionHandler(), new RequiredRequestBodyAdvice()) // 예외를 공통 실패응답으로 바꾸는 처리기, 필수 본문 누락 검사하는 Advice 등록
                .build();
    }

    @Test
    @DisplayName("업무 예외의 HTTP 상태와 상세 정보를 실패 응답으로 반환한다")
    void businessExceptionWithDetails() throws Exception {
        // given: 테스트 컨트롤러에서 상세 정보가 있는 업무 예외 발생

        // when & then
        mockMvc.perform(get("/test/business/details"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("CONCURRENT_UPDATE_CONFLICT"))
                .andExpect(jsonPath("$.error.message")
                        .value("다른 요청에 의해 데이터가 변경되었습니다. 다시 시도해주세요."))
                .andExpect(jsonPath("$.error.details.resourceId").value(1))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    @DisplayName("업무 예외의 상세 정보가 없으면 details를 null로 반환한다")
    void businessExceptionWithoutDetails() throws Exception {
        // given: 테스트 컨트롤러에서 상세 정보가 없는 업무 예외 발생

        // when & then
        mockMvc.perform(get("/test/business"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.error.message")
                        .value("요청 형식이 올바르지 않습니다."))
                .andExpect(jsonPath("$.error.details").value(nullValue()))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    @DisplayName("입력 검증에 실패하면 필드명과 이유를 실패 응답으로 반환한다")
    void validationFailure() throws Exception {
        // given: 필수 이름이 공백인 요청
        String requestBody = """
                {
                    "name": " "
                }
                """;

        // when & then
        mockMvc.perform(post("/test/validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("INVALID_INPUT_VALUE"))
                .andExpect(jsonPath("$.error.details.violations").isArray())
                .andExpect(jsonPath("$.error.details.violations.length()").value(1))
                .andExpect(jsonPath("$.error.details.violations[0].field").value("name"))
                .andExpect(jsonPath("$.error.details.violations[0].reason")
                        .value("이름은 필수입니다."))
                .andExpect(jsonPath("$.error.details.violations[0].rejectedValue")
                        .doesNotExist())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    @DisplayName("JSON 문법이 잘못되면 요청 본문 오류 응답을 반환한다")
    void request_whenJsonIsMalformed_returnsInvalidRequestBody() throws Exception {
        // given: 닫는 중괄호가 없는 JSON
        String requestBody = """
                {
                    "name": "테스트"
                """;

        // when & then
        mockMvc.perform(post("/test/validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.error.message")
                        .value("요청 본문 형식이 올바르지 않습니다."))
                .andExpect(jsonPath("$.error.details").value(nullValue()))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    @DisplayName("필수 쿼리 파라미터가 없으면 요청값 누락 응답을 반환한다")
    void request_whenRequiredQueryIsMissing_returnsMissingRequestValue() throws Exception {
        // when & then: quantity 없이 요청
        mockMvc.perform(get("/test/query"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("MISSING_REQUEST_VALUE"))
                .andExpect(jsonPath("$.error.message")
                        .value("필수 요청값이 누락되었습니다."))
                .andExpect(jsonPath("$.error.details").value(nullValue()))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    @DisplayName("숫자 파라미터에 문자를 보내면 입력값 오류 응답을 반환한다")
    void request_whenQueryTypeIsInvalid_returnsInvalidInputValue() throws Exception {
        // when & then: 숫자 대신 문자열로 요청
        mockMvc.perform(get("/test/query")
                        .param("quantity", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("INVALID_INPUT_VALUE"))
                .andExpect(jsonPath("$.error.message").value("입력값을 확인해주세요"))
                .andExpect(jsonPath("$.error.details").value(nullValue()))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    @DisplayName("지원하지 않는 HTTP 메서드는 405와 허용 메서드를 반환한다")
    void request_whenMethodIsUnsupported_returnsMethodNotAllowed() throws Exception {
        // when & then: GET 경로에 POST로 요청
        mockMvc.perform(post("/test/query"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string(HttpHeaders.ALLOW, containsString("GET")))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("METHOD_NOT_ALLOWED"))
                .andExpect(jsonPath("$.error.message")
                        .value("지원하지 않는 HTTP 메서드입니다."))
                .andExpect(jsonPath("$.error.details").value(nullValue()))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    @DisplayName("지원하지 않는 콘텐츠 형식이면 415 오류 응답을 반환한다")
    void request_whenContentTypeIsUnsupported_returnsUnsupportedMediaType() throws Exception {
        // when & then: DTO 요청 본문을 text/plain으로 전송
        mockMvc.perform(post("/test/validation")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("test"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("UNSUPPORTED_MEDIA_TYPE"))
                .andExpect(jsonPath("$.error.message")
                        .value("지원하지 않는 콘텐츠 형식입니다."))
                .andExpect(jsonPath("$.error.details").value(nullValue()))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    @DisplayName("등록되지 않은 URL이면 404 오류 응답을 반환한다")
    void request_whenUrlIsUnknown_returnsUrlNotFound() throws Exception {
        // when & then: 등록되지 않은 경로로 요청
        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("URL_NOT_FOUND"))
                .andExpect(jsonPath("$.error.message")
                        .value("요청한 주소를 찾을 수 없습니다."))
                .andExpect(jsonPath("$.error.details").value(nullValue()))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    @DisplayName("예상하지 못한 예외는 내부 메시지를 숨기고 500 오류 응답을 반환한다")
    void request_whenUnexpectedExceptionOccurs_returnsInternalServerError() throws Exception {
        // when & then: 테스트 컨트롤러에서 예상하지 못한 예외 발생
        mockMvc.perform(get("/test/unexpected-error"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("INTERNAL_SERVER_ERROR"))
                .andExpect(jsonPath("$.error.message").value("서버 내부 에러"))
                .andExpect(jsonPath("$.error.details").value(nullValue()))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(content().string(not(containsString("internal-error-test-marker"))));
    }

    @Test
    @DisplayName("필수 요청 헤더가 없으면 요청값 누락 응답을 반환한다")
    void request_whenRequiredHeaderIsMissing_returnsMissingRequestValue() throws Exception {
        // when & then: 테스트용 필수 헤더 없이 요청
        mockMvc.perform(get("/test/header"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("MISSING_REQUEST_VALUE"))
                .andExpect(jsonPath("$.error.message")
                        .value("필수 요청값이 누락되었습니다."))
                .andExpect(jsonPath("$.error.details").value(nullValue()))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    @DisplayName("정적 리소스를 찾지 못하면 공통 404 오류 응답을 반환한다")
    void request_whenStaticResourceIsMissing_returnsUrlNotFound() throws Exception {
        // given: 정적 리소스 처리 경로가 등록된 테스트용 MVC 환경
        try (AnnotationConfigWebApplicationContext context = new AnnotationConfigWebApplicationContext()) {
            context.setServletContext(new MockServletContext());
            context.register(ResourceTestConfig.class);
            context.refresh();
            MockMvc resourceMockMvc = webAppContextSetup(context).build();

            // when & then: 실제 리소스 처리기를 거쳐 누락 예외가 발생하는지 확인
            resourceMockMvc.perform(get("/test-resources/missing-resource-for-handler-test.txt"))
                    .andExpect(handler().handlerType(ResourceHttpRequestHandler.class))
                    .andExpect(result -> assertInstanceOf(
                            NoResourceFoundException.class, result.getResolvedException()))
                    .andExpect(status().isNotFound())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.error.code").value("URL_NOT_FOUND"))
                    .andExpect(jsonPath("$.error.message")
                            .value("요청한 주소를 찾을 수 없습니다."))
                    .andExpect(jsonPath("$.error.details").value(nullValue()))
                    .andExpect(jsonPath("$.timestamp").isNotEmpty())
                    .andExpect(jsonPath("$.data").doesNotExist());
        }
    }

    @Test
    @DisplayName("필수 요청 본문이 없으면 요청값 누락 응답을 반환한다")
    void request_whenRequiredBodyIsMissing_returnsMissingRequestValue() throws Exception {
        // when & then: Content-Type만 지정하고 본문 없이 요청
        mockMvc.perform(post("/test/validation")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("MISSING_REQUEST_VALUE"))
                .andExpect(jsonPath("$.error.message")
                        .value("필수 요청값이 누락되었습니다."))
                .andExpect(jsonPath("$.error.details").value(nullValue()))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    @DisplayName("선택적인 요청 본문은 없어도 허용한다")
    void request_whenOptionalBodyIsMissing_succeeds() throws Exception {
        mockMvc.perform(post("/test/optional-body")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().string(""));
    }

    @Test
    @DisplayName("빈 JSON 객체의 필수 필드 누락은 입력 검증 오류로 반환한다")
    void request_whenRequiredFieldIsMissing_returnsInvalidInputValue() throws Exception {
        mockMvc.perform(post("/test/validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_INPUT_VALUE"))
                .andExpect(jsonPath("$.error.details.violations[0].field").value("name"))
                .andExpect(jsonPath("$.error.details.violations[0].reason")
                        .value("이름은 필수입니다."));
    }

    @Test
    @DisplayName("정상 처리 결과는 성공 응답의 JSON 구조로 반환한다")
    void request_whenSuccessful_returnsApiResponse() throws Exception {
        mockMvc.perform(get("/test/success"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("테스트"))
                .andExpect(jsonPath("$.timestamp").isString())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.error").doesNotExist());
    }

    @Test
    @DisplayName("여러 필드의 검증 오류를 순서와 관계없이 모두 반환한다")
    void request_whenMultipleFieldsAreInvalid_returnsAllViolations() throws Exception {
        // given: 이름은 공백이고 이메일 형식은 잘못된 요청
        String requestBody = """
                {
                    "name": " ",
                    "email": "invalid-email-test-marker"
                }
                """;

        // when & then: 검증 오류 목록의 순서에 의존하지 않는다.
        mockMvc.perform(post("/test/multiple-validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("INVALID_INPUT_VALUE"))
                .andExpect(jsonPath("$.error.details.violations").value(containsInAnyOrder(
                        Map.of("field", "name", "reason", "이름은 필수입니다."),
                        Map.of("field", "email", "reason", "이메일 형식이 올바르지 않습니다.")
                )))
                .andExpect(content().string(not(containsString("invalid-email-test-marker"))));
    }

    @Test
    @DisplayName("정상 요청 본문은 누락 처리 없이 DTO로 변환해 컨트롤러에 전달한다")
    void request_whenBodyIsValid_returnsReceivedData() throws Exception {
        String requestBody = """
                {
                    "name": "정상 요청"
                }
                """;

        mockMvc.perform(post("/test/echo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("정상 요청"))
                .andExpect(jsonPath("$.error").doesNotExist());
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableWebMvc
    static class ResourceTestConfig implements WebMvcConfigurer {

        @Override
        public void addResourceHandlers(ResourceHandlerRegistry registry) {
            registry.addResourceHandler("/test-resources/**")
                    .addResourceLocations("classpath:/test-static/");
        }

        @Bean
        GlobalExceptionHandler globalExceptionHandler() {
            return new GlobalExceptionHandler();
        }
    }

    record TestRequest(
            @NotBlank(message = "이름은 필수입니다.")
            String name
    ) {
    }

    record MultipleFieldRequest(
            @NotBlank(message = "이름은 필수입니다.")
            String name,
            @Email(message = "이메일 형식이 올바르지 않습니다.")
            String email
    ) {
    }

    @RestController
    static class TestController {

        @GetMapping("/test/success")
        public ApiResponse<Map<String, String>> success() {
            return ApiResponse.success(Map.of("name", "테스트"));
        }

        @PostMapping("/test/multiple-validation")
        public void multipleValidation(@Valid @RequestBody MultipleFieldRequest request) {
        }

        @PostMapping("/test/echo")
        public ApiResponse<TestRequest> echo(@Valid @RequestBody TestRequest request) {
            return ApiResponse.success(request);
        }

        @GetMapping("/test/header")
        public void header(@RequestHeader("X-Test-Header") String testHeader) {
        }

        @GetMapping("/test/unexpected-error")
        public void unexpectedError() {
            throw new IllegalStateException("internal-error-test-marker");
        }

        @GetMapping("/test/query")
        public void query(@RequestParam("quantity") Integer quantity) {
        }

        @PostMapping("/test/validation")
        public void validateRequest(@Valid @RequestBody TestRequest request) {
        }

        @PostMapping("/test/optional-body")
        public void optionalBody(@RequestBody(required = false) TestRequest request) {
        }

        @GetMapping("/test/business/details")
        public void businessWithDetails() {
            throw new BusinessException(
                    ErrorCode.CONCURRENT_UPDATE_CONFLICT,
                    Map.of("resourceId", 1L)
            );
        }

        @GetMapping("/test/business")
        public void businessWithoutDetails() {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }
}

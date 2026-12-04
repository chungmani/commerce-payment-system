package com.example.commercepaymentsystem.domain.member.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record MemberCreateRequest(

        @Email(message = "올바른 이메일 형식을 입력해주세요.")
        @NotBlank(message = "이메일을 입력해주세요.")
        @Size(max = 255, message = "이메일은 255자 이하여야합니다.")
        String email,

        @NotBlank(message = "비밀번호를 입력해주세요.")
        @Size(min = 8, max = 64, message = "8~64자 사이로 입력해주세요.")
        String password,

        @NotBlank(message = "이름을 입력해주세요.")
        @Size(max = 50, message = "이름은 50자 이하여야합니다.")
        String name,

        @NotBlank(message = "전화번호를 입력해주세요.")
        @Pattern(
                regexp = "^010-\\d{4}-\\d{4}$",
                message = "전화번호는 010-1234-5678 형식으로 입력해주세요."
        )
        String phoneNumber
) {
}

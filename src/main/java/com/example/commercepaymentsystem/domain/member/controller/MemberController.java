package com.example.commercepaymentsystem.domain.member.controller;

import com.example.commercepaymentsystem.common.response.ApiResponse;
import com.example.commercepaymentsystem.domain.member.dto.request.MemberCreateRequest;
import com.example.commercepaymentsystem.domain.member.dto.response.MemberCreateResponse;
import com.example.commercepaymentsystem.domain.member.service.MemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/members")
public class MemberController {

    private final MemberService memberService;

    // 회원가입
    @PostMapping
    public ResponseEntity<ApiResponse<MemberCreateResponse>> createMember(
            @Valid @RequestBody MemberCreateRequest request
    ) {
        MemberCreateResponse response = memberService.createMember(request);

        return ResponseEntity.created(URI.create("/api/members/me"))
                .body(ApiResponse.success(response));
    }
}

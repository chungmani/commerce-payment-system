package com.example.commercepaymentsystem.domain.member.service;

import com.example.commercepaymentsystem.common.exception.BusinessException;
import com.example.commercepaymentsystem.common.exception.ErrorCode;
import com.example.commercepaymentsystem.domain.member.dto.request.MemberCreateRequest;
import com.example.commercepaymentsystem.domain.member.dto.response.MemberCreateResponse;
import com.example.commercepaymentsystem.domain.member.entity.Member;
import com.example.commercepaymentsystem.domain.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    // 회원가입
    // TODO: 동시성처리
    @Transactional
    public MemberCreateResponse createMember(MemberCreateRequest request) {
        if (memberRepository.existsByEmail(request.email())) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }

        // BCrypt 입력 제한에 맞춰 비밀번호가 UTF-8 기준 72바이트를 초과하면 거부한다.
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE);
        }

        String hashedPassword = passwordEncoder.encode(request.password());

        Member member = new Member(request.email(), hashedPassword, request.name(), request.phoneNumber());

        Member savedMember = memberRepository.save(member);

        return MemberCreateResponse.from(savedMember);
    }
}

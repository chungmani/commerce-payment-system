package com.example.commercepaymentsystem.domain.member.service;

import com.example.commercepaymentsystem.common.exception.BusinessException;
import com.example.commercepaymentsystem.common.exception.ErrorCode;
import com.example.commercepaymentsystem.domain.member.dto.request.MemberCreateRequest;
import com.example.commercepaymentsystem.domain.member.dto.response.MemberCreateResponse;
import com.example.commercepaymentsystem.domain.member.entity.Member;
import com.example.commercepaymentsystem.domain.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberService {

    private final MemberRepository memberRepository;

    // 회원가입
    // TODO: 비밀번호 암호화, 동시성처리
    @Transactional
    public MemberCreateResponse createMember(MemberCreateRequest request) {
        if (memberRepository.existsByEmail(request.email())) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }

        Member member = new Member(request.email(), request.password(), request.name(), request.phoneNumber());

        Member savedMember = memberRepository.save(member);

        return MemberCreateResponse.from(savedMember);
    }
}

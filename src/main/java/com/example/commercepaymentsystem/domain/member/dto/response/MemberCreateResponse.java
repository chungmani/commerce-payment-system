package com.example.commercepaymentsystem.domain.member.dto.response;

import com.example.commercepaymentsystem.domain.member.entity.Member;

import java.time.Instant;

public record MemberCreateResponse(
        Long memberId,
        String email,
        String name,
        String phoneNumber,
        long pointBalance,
        Instant createdAt
) {
    public static MemberCreateResponse from(Member member) {
        return new MemberCreateResponse(
                member.getId(),
                member.getEmail(),
                member.getName(),
                member.getPhoneNumber(),
                member.getPointBalance(),
                member.getCreatedAt()
        );
    }
}

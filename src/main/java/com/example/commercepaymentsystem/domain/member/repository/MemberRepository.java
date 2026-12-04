package com.example.commercepaymentsystem.domain.member.repository;

import com.example.commercepaymentsystem.domain.member.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberRepository extends JpaRepository<Member, Long> {
    boolean existsByEmail(String email);
}

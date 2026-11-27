package com.example.commercepaymentsystem.domain.member.entity;

import com.example.commercepaymentsystem.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "members")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, length = 255, name = "email", nullable = false)
    private String email;

    @Column(length = 100, name = "password_hash", nullable = false)
    private String password;

    @Column(length = 50, name = "name", nullable = false)
    private String name;

    @Column(length = 20, name = "phone_number", nullable = false)
    private String phoneNumber;

    @Column(name = "point_balance")
    private long pointBalance;

    public Member(String email, String password, String name, String phoneNumber) {
        this.email = email;
        this.password = password;
        this.name = name;
        this.phoneNumber = phoneNumber;
        this.pointBalance = 0;
    }
}

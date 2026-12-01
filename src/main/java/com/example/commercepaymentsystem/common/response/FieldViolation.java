package com.example.commercepaymentsystem.common.response;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class FieldViolation {

    private final String field;
    private final String reason;
}

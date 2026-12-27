package com.course.library.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** JSON body of POST /api/loans. */
public record LoanRequest(
        @NotNull(message = "copyId is required") @Positive(message = "copyId must be positive") Long copyId,
        @NotNull(message = "memberId is required") @Positive(message = "memberId must be positive") Long memberId) {
}

package com.course.library.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record LoanPolicyForm(
        @NotNull(message = "Loan period is required") @Min(value = 1, message = "At least 1 day")
        @Max(value = 120, message = "At most 120 days") Integer loanDays,
        @NotNull(message = "Maximum loans is required") @Min(value = 1, message = "At least 1")
        @Max(value = 50, message = "At most 50") Integer maxActiveLoans) {
}

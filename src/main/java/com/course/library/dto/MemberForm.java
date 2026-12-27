package com.course.library.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MemberForm(
        @NotBlank(message = "Full name is required") @Size(max = 120, message = "Name is too long") String fullName,
        @NotBlank(message = "Email is required") @Email(message = "Email is not valid")
        @Size(max = 160, message = "Email is too long") String email) {
}

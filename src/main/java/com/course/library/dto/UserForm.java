package com.course.library.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserForm(
        @NotBlank(message = "Username is required")
        @Pattern(regexp = "[a-zA-Z0-9._-]{3,60}", message = "Username: 3 to 60 letters, digits, dot, dash or underscore") String username,
        @NotBlank(message = "Password is required")
        @Size(min = 10, max = 72, message = "Password must be 10 to 72 characters") String password,
        @NotBlank(message = "Role is required")
        @Pattern(regexp = "LIBRARIAN|ADMIN", message = "Role must be LIBRARIAN or ADMIN") String role) {
}

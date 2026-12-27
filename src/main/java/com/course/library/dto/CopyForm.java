package com.course.library.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CopyForm(
        @NotBlank(message = "Barcode is required")
        @Pattern(regexp = "[A-Za-z0-9-]{3,30}", message = "Barcode: 3 to 30 letters, digits or dashes") String barcode) {
}

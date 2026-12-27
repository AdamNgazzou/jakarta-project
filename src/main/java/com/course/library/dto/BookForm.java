package com.course.library.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BookForm(
        @NotBlank(message = "Title is required") @Size(max = 200, message = "Title is too long") String title,
        @NotBlank(message = "Author is required") @Size(max = 120, message = "Author is too long") String author,
        @NotBlank(message = "ISBN is required")
        @Pattern(regexp = "[0-9Xx-]{10,17}", message = "ISBN must be 10 to 17 digits or dashes") String isbn,
        @Min(value = 1450, message = "Year looks wrong") @Max(value = 2100, message = "Year looks wrong") Integer publicationYear,
        @NotNull(message = "Choose a category") Long categoryId) {
}

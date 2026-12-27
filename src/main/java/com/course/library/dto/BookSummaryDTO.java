package com.course.library.dto;

/** A catalogue row: the book plus how many copies exist and how many are on the shelf. */
public record BookSummaryDTO(Long id, String title, String author, String isbn, Integer publicationYear,
                             Long categoryId, String category, Long totalCopies, Long availableCopies) {
}

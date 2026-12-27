package com.course.library.dto;

import com.course.library.model.CopyStatus;

import java.time.LocalDate;

/** One physical copy. {@code dueDate} is set only while the copy is on loan. */
public record CopyDTO(Long id, String barcode, CopyStatus status, Long bookId, String bookTitle, LocalDate dueDate) {
}

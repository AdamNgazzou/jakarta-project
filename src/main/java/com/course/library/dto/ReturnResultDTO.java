package com.course.library.dto;

/**
 * Result of a return. {@code alreadyReturned} is true when the loan had been closed by an
 * earlier request: the return is idempotent, so this is reported, not treated as an error.
 */
public record ReturnResultDTO(LoanDTO loan, boolean alreadyReturned) {
}

package com.course.library.dto;

import com.course.library.model.Loan;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public record LoanDTO(Long id, Long copyId, String barcode, Long bookId, String bookTitle,
                      Long memberId, String memberNo, String memberName,
                      LocalDateTime borrowedAt, LocalDate dueDate, LocalDateTime returnedAt,
                      String checkedOutBy, String returnedBy, boolean open, long daysOverdue) {

    /** Maps an entity whose copy, book and member were fetched in the same transaction. */
    public static LoanDTO from(Loan loan, LocalDate today) {
        boolean open = loan.getReturnedAt() == null;
        long overdue = open && loan.getDueDate().isBefore(today)
                ? ChronoUnit.DAYS.between(loan.getDueDate(), today) : 0;
        return new LoanDTO(loan.getId(),
                loan.getCopy().getId(), loan.getCopy().getBarcode(),
                loan.getCopy().getBook().getId(), loan.getCopy().getBook().getTitle(),
                loan.getMember().getId(), loan.getMember().getMemberNo(), loan.getMember().getFullName(),
                loan.getBorrowedAt(), loan.getDueDate(), loan.getReturnedAt(),
                loan.getCheckedOutBy(), loan.getReturnedBy(), open, overdue);
    }

    public boolean isOverdue() {
        return daysOverdue > 0;
    }
}

package com.course.library.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** One copy lent to one member. {@code returnedAt == null} means the loan is still open. */
@Entity
@Table(name = "loans")
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "copy_id", nullable = false)
    private Copy copy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(name = "borrowed_at", nullable = false)
    private LocalDateTime borrowedAt;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "returned_at")
    private LocalDateTime returnedAt;

    @Column(name = "returned_by", length = 60)
    private String returnedBy;

    @Column(name = "checked_out_by", nullable = false, length = 60)
    private String checkedOutBy;

    @Version
    private Long version;

    public Loan() {
    }

    public Loan(Copy copy, Member member, LocalDateTime borrowedAt, LocalDate dueDate, String checkedOutBy) {
        this.copy = copy;
        this.member = member;
        this.borrowedAt = borrowedAt;
        this.dueDate = dueDate;
        this.checkedOutBy = checkedOutBy;
    }

    public boolean isOpen() {
        return returnedAt == null;
    }

    public Long getId() { return id; }
    public Copy getCopy() { return copy; }
    public Member getMember() { return member; }
    public LocalDateTime getBorrowedAt() { return borrowedAt; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDateTime getReturnedAt() { return returnedAt; }
    public String getReturnedBy() { return returnedBy; }
    public String getCheckedOutBy() { return checkedOutBy; }
    public Long getVersion() { return version; }
}

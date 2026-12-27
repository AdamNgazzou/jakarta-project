package com.course.library.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/** Library-wide loan rules, edited by the admin. A single row. */
@Entity
@Table(name = "loan_policy")
public class LoanPolicy {

    public static final int DEFAULT_LOAN_DAYS = 14;
    public static final int DEFAULT_MAX_ACTIVE_LOANS = 5;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "loan_days", nullable = false)
    private Integer loanDays = DEFAULT_LOAN_DAYS;

    @Column(name = "max_active_loans", nullable = false)
    private Integer maxActiveLoans = DEFAULT_MAX_ACTIVE_LOANS;

    @Version
    private Long version;

    public LoanPolicy() {
    }

    public LoanPolicy(Integer loanDays, Integer maxActiveLoans) {
        this.loanDays = loanDays;
        this.maxActiveLoans = maxActiveLoans;
    }

    public Long getId() { return id; }
    public Integer getLoanDays() { return loanDays; }
    public void setLoanDays(Integer loanDays) { this.loanDays = loanDays; }
    public Integer getMaxActiveLoans() { return maxActiveLoans; }
    public void setMaxActiveLoans(Integer maxActiveLoans) { this.maxActiveLoans = maxActiveLoans; }
    public Long getVersion() { return version; }
}

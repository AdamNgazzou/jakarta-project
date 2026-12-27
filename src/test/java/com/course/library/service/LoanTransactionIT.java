package com.course.library.service;

import com.course.library.dto.LoanDTO;
import com.course.library.dto.LoanRequest;
import com.course.library.dto.ReturnResultDTO;
import com.course.library.model.Copy;
import com.course.library.model.CopyStatus;
import com.course.library.model.Loan;
import com.course.library.model.Member;
import com.course.library.repository.CopyRepository;
import com.course.library.repository.LoanPolicyRepository;
import com.course.library.repository.LoanRepository;
import com.course.library.repository.MemberRepository;
import com.course.library.support.TestDatabase;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static com.course.library.support.TestDatabase.LIBRARIAN;
import static com.course.library.support.TestDatabase.inTransaction;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Borrow and return against a real database (H2): transaction boundaries and the business rules. */
class LoanTransactionIT {

    private static final ZoneId ZONE = ZoneId.of("Africa/Tunis");
    private static final Clock JAN_10 = Clock.fixed(Instant.parse("2026-01-10T09:00:00Z"), ZONE);

    private Long copyId;
    private Long memberId;

    @BeforeEach
    void setUp() {
        TestDatabase.clean();
        TestDatabase.newPolicy(14, 2);
        copyId = TestDatabase.newBookWithCopies("Refactoring", "9780134757599", 3)[0];
        memberId = TestDatabase.newMember("Dina");
    }

    /**
     * If creating the loan fails AFTER the copy was claimed, the claim must not survive.
     * The loan insert is made to fail; the transaction rolls back (as the container does for
     * a @Transactional method that throws) and the copy is AVAILABLE again, with no loan row.
     */
    @Test
    void borrowRollsBackTheCopyClaimWhenTheLoanCannotBeCreated() {
        EntityManager em = TestDatabase.emf().createEntityManager();
        LoanRepository failingLoans = new LoanRepository(em) {
            @Override
            public void save(Loan loan) {
                throw new IllegalStateException("simulated failure while inserting the loan");
            }
        };
        LoanService service = new LoanService(new CopyRepository(em), failingLoans, new MemberRepository(em),
                new LoanPolicyRepository(em), TestDatabase.validator(), JAN_10);

        EntityTransaction tx = em.getTransaction();
        tx.begin();
        assertThrows(IllegalStateException.class, () -> service.borrow(LIBRARIAN, new LoanRequest(copyId, memberId)));
        // Inside the failed transaction the copy really had been claimed...
        assertEquals(CopyStatus.ON_LOAN, statusInside(em, copyId));
        tx.rollback();
        em.close();

        // ...and after the rollback nothing of it remains.
        assertEquals(CopyStatus.AVAILABLE, status(copyId));
        long loans = inTransaction(e -> e.createQuery("SELECT COUNT(l) FROM Loan l", Long.class).getSingleResult());
        assertEquals(0L, loans);
    }

    @Test
    void borrowCreatesALoanWithTheDueDateFromThePolicy() {
        LoanDTO loan = inTransaction(em -> TestDatabase.loanService(em, JAN_10).borrow(LIBRARIAN, new LoanRequest(copyId, memberId)));

        assertNotNull(loan.id());
        assertEquals(LocalDate.of(2026, 1, 24), loan.dueDate(), "10 January + 14 days");
        assertEquals("librarian", loan.checkedOutBy());
        assertTrue(loan.open());
        assertEquals(CopyStatus.ON_LOAN, status(copyId));
    }

    @Test
    void returningTheSameLoanTwiceIsIdempotent() {
        LoanDTO loan = inTransaction(em -> TestDatabase.loanService(em).borrow(LIBRARIAN, new LoanRequest(copyId, memberId)));

        ReturnResultDTO first = inTransaction(em -> TestDatabase.loanService(em).returnLoan(LIBRARIAN, loan.id()));
        ReturnResultDTO second = inTransaction(em -> TestDatabase.loanService(em).returnLoan(LIBRARIAN, loan.id()));

        assertFalse(first.alreadyReturned());
        assertTrue(second.alreadyReturned());
        assertEquals(first.loan().returnedAt(), second.loan().returnedAt(), "the second call did not overwrite the return time");
        assertEquals(CopyStatus.AVAILABLE, status(copyId));
    }

    @Test
    void aReturnedCopyCanBeBorrowedAgain() {
        LoanDTO first = inTransaction(em -> TestDatabase.loanService(em).borrow(LIBRARIAN, new LoanRequest(copyId, memberId)));
        inTransaction(em -> TestDatabase.loanService(em).returnLoan(LIBRARIAN, first.id()));

        LoanDTO second = inTransaction(em -> TestDatabase.loanService(em).borrow(LIBRARIAN, new LoanRequest(copyId, memberId)));

        assertTrue(second.id() > first.id());
        List<LoanDTO> history = inTransaction(em -> TestDatabase.loanService(em).loansOfMember(LIBRARIAN, memberId));
        assertEquals(2, history.size(), "loan history keeps both loans");
    }

    @Test
    void aMemberCannotExceedTheLoanLimit() {
        Long[] copies = TestDatabase.newBookWithCopies("Clean Code", "9780132350884", 3);
        inTransaction(em -> TestDatabase.loanService(em).borrow(LIBRARIAN, new LoanRequest(copies[0], memberId)));
        inTransaction(em -> TestDatabase.loanService(em).borrow(LIBRARIAN, new LoanRequest(copies[1], memberId)));

        ConflictException e = assertThrows(ConflictException.class, () ->
                inTransaction(em -> TestDatabase.loanService(em).borrow(LIBRARIAN, new LoanRequest(copies[2], memberId))));
        assertTrue(e.getMessage().contains("limit 2"));
        assertEquals(CopyStatus.AVAILABLE, status(copies[2]), "the refused copy stays on the shelf");
    }

    @Test
    void aDeactivatedMemberCannotBorrow() {
        inTransaction(em -> {
            em.find(Member.class, memberId).setActive(false);
            return null;
        });
        assertThrows(ConflictException.class, () ->
                inTransaction(em -> TestDatabase.loanService(em).borrow(LIBRARIAN, new LoanRequest(copyId, memberId))));
        assertEquals(CopyStatus.AVAILABLE, status(copyId));
    }

    @Test
    void aLostCopyCannotBeBorrowed() {
        inTransaction(em -> new CopyRepository(em).markLostIfAvailable(copyId));
        CopyNotAvailableException e = assertThrows(CopyNotAvailableException.class, () ->
                inTransaction(em -> TestDatabase.loanService(em).borrow(LIBRARIAN, new LoanRequest(copyId, memberId))));
        assertTrue(e.getMessage().contains("lost"));
    }

    @Test
    void unknownCopyOrMemberIsNotFound() {
        assertThrows(NotFoundException.class, () ->
                inTransaction(em -> TestDatabase.loanService(em).borrow(LIBRARIAN, new LoanRequest(999_999L, memberId))));
        assertThrows(NotFoundException.class, () ->
                inTransaction(em -> TestDatabase.loanService(em).borrow(LIBRARIAN, new LoanRequest(copyId, 999_999L))));
        assertThrows(NotFoundException.class, () ->
                inTransaction(em -> TestDatabase.loanService(em).returnLoan(LIBRARIAN, 999_999L)));
    }

    @Test
    void overdueListShowsOnlyOpenLoansPastTheirDueDate() {
        Long[] copies = TestDatabase.newBookWithCopies("SQL Antipatterns", "9781934356555", 2);
        // both borrowed on 10 January, due 24 January
        inTransaction(em -> TestDatabase.loanService(em, JAN_10).borrow(LIBRARIAN, new LoanRequest(copies[0], memberId)));
        LoanDTO returned = inTransaction(em -> TestDatabase.loanService(em, JAN_10).borrow(LIBRARIAN, new LoanRequest(copies[1], memberId)));
        inTransaction(em -> TestDatabase.loanService(em, JAN_10).returnLoan(LIBRARIAN, returned.id()));

        Clock feb1 = Clock.fixed(Instant.parse("2026-02-01T09:00:00Z"), ZONE);
        List<LoanDTO> overdue = inTransaction(em -> TestDatabase.loanService(em, feb1).overdueLoans(LIBRARIAN));

        assertEquals(1, overdue.size());
        assertEquals(8, overdue.get(0).daysOverdue(), "24 January -> 1 February");
        Clock jan24 = Clock.fixed(Instant.parse("2026-01-24T09:00:00Z"), ZONE);
        assertTrue(inTransaction(em -> TestDatabase.loanService(em, jan24).overdueLoans(LIBRARIAN)).isEmpty(),
                "due today is not overdue yet");
    }

    private static CopyStatus status(Long id) {
        return inTransaction(em -> statusInside(em, id));
    }

    private static CopyStatus statusInside(EntityManager em, Long id) {
        return em.createQuery("SELECT c.status FROM Copy c WHERE c.id = :id", CopyStatus.class)
                .setParameter("id", id).getSingleResult();
    }
}

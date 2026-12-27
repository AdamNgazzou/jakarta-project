package com.course.library.service;

import com.course.library.dto.LoanDTO;
import com.course.library.dto.LoanRequest;
import com.course.library.dto.ReturnResultDTO;
import com.course.library.model.Copy;
import com.course.library.model.CopyStatus;
import com.course.library.support.TestDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static com.course.library.support.TestDatabase.LIBRARIAN;
import static com.course.library.support.TestDatabase.inTransaction;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE HARD PART under concurrency, against a real database (H2).
 *
 * <p>Each thread plays one librarian: its own EntityManager, its own transaction, the real
 * LoanService and repositories. A CyclicBarrier releases all threads at the same instant so
 * their transactions overlap. If borrow were "read status, then write", several threads would
 * see AVAILABLE and the copy would be lent twice; these tests would then fail.
 */
class LoanConcurrencyIT {

    private static final int THREADS = 8;

    @BeforeEach
    void setUp() {
        TestDatabase.clean();
        TestDatabase.newPolicy(14, 5);
    }

    /** Two librarians lend the SAME copy to two DIFFERENT members at the same moment. */
    @RepeatedTest(20)
    void twoConcurrentBorrowsOfTheLastCopy_exactlyOneSucceeds() throws Exception {
        Long copyId = TestDatabase.newBookWithCopies("Last Copy", "ISBN-" + System.nanoTime(), 1)[0];
        Long memberA = TestDatabase.newMember("Alice");
        Long memberB = TestDatabase.newMember("Bob");

        List<Outcome> outcomes = runConcurrently(List.of(
                () -> borrow(copyId, memberA),
                () -> borrow(copyId, memberB)));

        assertExactlyOneBorrowWon(outcomes, copyId);
    }

    /** Eight librarians, eight members, one copy. */
    @Test
    void manyConcurrentBorrowsOfOneCopy_exactlyOneSucceeds() throws Exception {
        Long copyId = TestDatabase.newBookWithCopies("Popular Book", "ISBN-MANY", 1)[0];
        List<Callable<Outcome>> tasks = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            Long member = TestDatabase.newMember("Member " + i);
            tasks.add(() -> borrow(copyId, member));
        }

        assertExactlyOneBorrowWon(runConcurrently(tasks), copyId);
    }

    /** Eight librarians process the return of the same loan at the same moment. */
    @Test
    void manyConcurrentReturnsOfOneLoan_closeItExactlyOnce() throws Exception {
        Long copyId = TestDatabase.newBookWithCopies("Returned Book", "ISBN-RET", 1)[0];
        Long member = TestDatabase.newMember("Carol");
        LoanDTO loan = inTransaction(em -> TestDatabase.loanService(em).borrow(LIBRARIAN, new LoanRequest(copyId, member)));

        List<Callable<Outcome>> tasks = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            tasks.add(() -> {
                ReturnResultDTO r = inTransaction(em -> TestDatabase.loanService(em).returnLoan(LIBRARIAN, loan.id()));
                return r.alreadyReturned() ? Outcome.ALREADY_RETURNED : Outcome.RETURNED;
            });
        }
        List<Outcome> outcomes = runConcurrently(tasks);

        assertEquals(1, outcomes.stream().filter(o -> o == Outcome.RETURNED).count(),
                "exactly one call closes the loan: " + outcomes);
        assertEquals(THREADS - 1, outcomes.stream().filter(o -> o == Outcome.ALREADY_RETURNED).count(),
                "every other call is told it was already returned, none fails: " + outcomes);
        assertEquals(CopyStatus.AVAILABLE, copyStatus(copyId));
        assertEquals(1L, countLoans(copyId), "still one loan row, not one per return");
        assertEquals(0L, countOpenLoans(copyId));
    }

    // ---------- helpers ----------

    enum Outcome { BORROWED, NOT_AVAILABLE, RETURNED, ALREADY_RETURNED, OTHER_ERROR }

    private Outcome borrow(Long copyId, Long memberId) {
        try {
            inTransaction(em -> TestDatabase.loanService(em).borrow(LIBRARIAN, new LoanRequest(copyId, memberId)));
            return Outcome.BORROWED;
        } catch (CopyNotAvailableException e) {
            return Outcome.NOT_AVAILABLE;
        }
    }

    private void assertExactlyOneBorrowWon(List<Outcome> outcomes, Long copyId) {
        assertEquals(1, outcomes.stream().filter(o -> o == Outcome.BORROWED).count(),
                "exactly one borrow succeeds: " + outcomes);
        assertTrue(outcomes.stream().allMatch(o -> o == Outcome.BORROWED || o == Outcome.NOT_AVAILABLE),
                "every loser gets a clean CopyNotAvailableException: " + outcomes);
        assertEquals(CopyStatus.ON_LOAN, copyStatus(copyId));
        assertEquals(1L, countOpenLoans(copyId), "one open loan for the copy, never two");
    }

    /** Starts every task at the same instant (barrier) and collects the outcomes. */
    private static List<Outcome> runConcurrently(List<Callable<Outcome>> tasks) throws Exception {
        CyclicBarrier startLine = new CyclicBarrier(tasks.size());
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        try {
            List<Future<Outcome>> futures = new ArrayList<>();
            for (Callable<Outcome> task : tasks) {
                futures.add(pool.submit(() -> {
                    startLine.await(5, TimeUnit.SECONDS);
                    try {
                        return task.call();
                    } catch (RuntimeException e) {
                        e.printStackTrace();
                        return Outcome.OTHER_ERROR;
                    }
                }));
            }
            List<Outcome> outcomes = new ArrayList<>();
            for (Future<Outcome> f : futures) {
                outcomes.add(f.get(30, TimeUnit.SECONDS));
            }
            return outcomes;
        } finally {
            pool.shutdownNow();
        }
    }

    private static CopyStatus copyStatus(Long copyId) {
        return inTransaction(em -> em.find(Copy.class, copyId).getStatus());
    }

    private static long countOpenLoans(Long copyId) {
        return inTransaction(em -> em.createQuery(
                "SELECT COUNT(l) FROM Loan l WHERE l.copy.id = :id AND l.returnedAt IS NULL", Long.class)
                .setParameter("id", copyId).getSingleResult());
    }

    private static long countLoans(Long copyId) {
        return inTransaction(em -> em.createQuery("SELECT COUNT(l) FROM Loan l WHERE l.copy.id = :id", Long.class)
                .setParameter("id", copyId).getSingleResult());
    }
}

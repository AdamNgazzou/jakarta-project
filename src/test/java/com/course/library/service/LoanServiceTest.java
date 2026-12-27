package com.course.library.service;

import com.course.library.dto.LoanRequest;
import com.course.library.dto.ReturnResultDTO;
import com.course.library.dto.SessionUser;
import com.course.library.model.Book;
import com.course.library.model.Category;
import com.course.library.model.Copy;
import com.course.library.model.CopyStatus;
import com.course.library.model.Loan;
import com.course.library.model.LoanPolicy;
import com.course.library.model.Member;
import com.course.library.repository.CopyRepository;
import com.course.library.repository.LoanPolicyRepository;
import com.course.library.repository.LoanRepository;
import com.course.library.repository.MemberRepository;
import jakarta.validation.Validation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** LoanService rules in isolation: repositories are mocked, so no database is involved. */
@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    private static final SessionUser LIBRARIAN = new SessionUser(1L, "lib", "LIBRARIAN");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-03-02T10:00:00Z"), ZoneId.of("UTC"));

    @Mock private CopyRepository copyRepository;
    @Mock private LoanRepository loanRepository;
    @Mock private MemberRepository memberRepository;
    @Mock private LoanPolicyRepository policyRepository;

    private LoanService service;
    private Member member;
    private Copy copy;
    private Loan lastSavedLoan;

    @BeforeEach
    void setUp() {
        service = new LoanService(copyRepository, loanRepository, memberRepository, policyRepository,
                Validation.buildDefaultValidatorFactory().getValidator(), CLOCK);
        member = new Member("M-00007", "Sara", "sara@example.edu", LocalDate.of(2026, 1, 1));
        copy = new Copy("DP-1", new Book("Design Patterns", "Gamma", "9780201633610", 1994, new Category("SE")));
    }

    @Test
    void borrowClaimsTheCopyBeforeCreatingTheLoan() {
        when(memberRepository.findByIdForUpdate(7L)).thenReturn(member);
        when(policyRepository.findCurrent()).thenReturn(new LoanPolicy(21, 5));
        when(loanRepository.countOpenByMember(any())).thenReturn(0L);
        when(copyRepository.markOnLoanIfAvailable(3L)).thenReturn(1);
        when(copyRepository.findById(3L)).thenReturn(copy);
        when(loanRepository.findWithDetails(any())).thenAnswer(inv -> lastSavedLoan);
        doAnswer(inv -> { lastSavedLoan = inv.getArgument(0); return null; })
                .when(loanRepository).save(any(Loan.class));

        var dto = service.borrow(LIBRARIAN, new LoanRequest(3L, 7L));

        InOrder order = inOrder(copyRepository, loanRepository);
        order.verify(copyRepository).markOnLoanIfAvailable(3L);
        order.verify(loanRepository).save(any(Loan.class));
        assertEquals(LocalDate.of(2026, 3, 23), dto.dueDate(), "2 March + 21 days from the policy");
        assertEquals("lib", dto.checkedOutBy());
    }

    @Test
    void borrowOfACopyThatIsNotAvailableIsAConflictAndCreatesNoLoan() {
        when(memberRepository.findByIdForUpdate(7L)).thenReturn(member);
        when(policyRepository.findCurrent()).thenReturn(new LoanPolicy(14, 5));
        when(loanRepository.countOpenByMember(any())).thenReturn(0L);
        when(copyRepository.markOnLoanIfAvailable(3L)).thenReturn(0);
        copy.setStatus(CopyStatus.ON_LOAN);
        when(copyRepository.findById(3L)).thenReturn(copy);

        CopyNotAvailableException e = assertThrows(CopyNotAvailableException.class,
                () -> service.borrow(LIBRARIAN, new LoanRequest(3L, 7L)));

        assertTrue(e.getMessage().contains("DP-1"));
        assertEquals(409, e.status());
        verify(loanRepository, never()).save(any());
    }

    @Test
    void borrowOfAnUnknownCopyIsNotFound() {
        when(memberRepository.findByIdForUpdate(7L)).thenReturn(member);
        when(policyRepository.findCurrent()).thenReturn(null); // falls back to the default policy
        when(loanRepository.countOpenByMember(any())).thenReturn(0L);
        when(copyRepository.markOnLoanIfAvailable(99L)).thenReturn(0);
        when(copyRepository.findById(99L)).thenReturn(null);

        assertThrows(NotFoundException.class, () -> service.borrow(LIBRARIAN, new LoanRequest(99L, 7L)));
    }

    @Test
    void deactivatedMemberIsRefusedBeforeTheCopyIsTouched() {
        member.setActive(false);
        when(memberRepository.findByIdForUpdate(7L)).thenReturn(member);

        assertThrows(ConflictException.class, () -> service.borrow(LIBRARIAN, new LoanRequest(3L, 7L)));
        verifyNoInteractions(copyRepository);
    }

    @Test
    void memberAtTheLoanLimitIsRefusedBeforeTheCopyIsTouched() {
        when(memberRepository.findByIdForUpdate(7L)).thenReturn(member);
        when(policyRepository.findCurrent()).thenReturn(new LoanPolicy(14, 2));
        when(loanRepository.countOpenByMember(any())).thenReturn(2L);

        ConflictException e = assertThrows(ConflictException.class, () -> service.borrow(LIBRARIAN, new LoanRequest(3L, 7L)));
        assertTrue(e.getMessage().contains("limit 2"));
        verifyNoInteractions(copyRepository);
    }

    @Test
    void borrowRequiresALoggedInStaffMember() {
        assertThrows(NotAuthenticatedException.class, () -> service.borrow(null, new LoanRequest(3L, 7L)));
        assertThrows(ForbiddenException.class,
                () -> service.borrow(new SessionUser(5L, "x", "VISITOR"), new LoanRequest(3L, 7L)));
        verifyNoInteractions(copyRepository, memberRepository, loanRepository);
    }

    @Test
    void borrowValidatesTheRequest() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.borrow(LIBRARIAN, new LoanRequest(null, -1L)));
        assertEquals("copyId is required", e.getFieldErrors().get("copyId"));
        assertEquals("memberId must be positive", e.getFieldErrors().get("memberId"));
        assertThrows(ValidationException.class, () -> service.borrow(LIBRARIAN, null));
    }

    @Test
    void firstReturnClosesTheLoanAndPutsTheCopyBack() {
        Loan loan = openLoan();
        when(loanRepository.closeIfOpen(eq(10L), any(LocalDateTime.class), eq("lib"))).thenReturn(1);
        when(loanRepository.findWithDetails(10L)).thenReturn(loan);

        ReturnResultDTO result = service.returnLoan(LIBRARIAN, 10L);

        assertFalse(result.alreadyReturned());
        verify(copyRepository).markAvailableIfOnLoan(any());
    }

    @Test
    void secondReturnChangesNothingAndSaysAlreadyReturned() {
        Loan loan = openLoan();
        when(loanRepository.closeIfOpen(eq(10L), any(LocalDateTime.class), eq("lib"))).thenReturn(0);
        when(loanRepository.findWithDetails(10L)).thenReturn(loan);

        ReturnResultDTO result = service.returnLoan(LIBRARIAN, 10L);

        assertTrue(result.alreadyReturned());
        verify(copyRepository, never()).markAvailableIfOnLoan(anyLong());
    }

    @Test
    void returnOfAnUnknownLoanIsNotFound() {
        when(loanRepository.closeIfOpen(eq(99L), any(LocalDateTime.class), eq("lib"))).thenReturn(0);
        when(loanRepository.findWithDetails(99L)).thenReturn(null);

        assertThrows(NotFoundException.class, () -> service.returnLoan(LIBRARIAN, 99L));
    }

    private Loan openLoan() {
        return new Loan(copy, member, LocalDateTime.of(2026, 2, 1, 10, 0), LocalDate.of(2026, 2, 15), "lib");
    }
}

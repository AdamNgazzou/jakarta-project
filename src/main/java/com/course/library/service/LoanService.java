package com.course.library.service;

import com.course.library.dto.LoanDTO;
import com.course.library.dto.LoanRequest;
import com.course.library.dto.ReturnResultDTO;
import com.course.library.dto.SessionUser;
import com.course.library.model.Copy;
import com.course.library.model.CopyStatus;
import com.course.library.model.Loan;
import com.course.library.model.LoanPolicy;
import com.course.library.model.Member;
import com.course.library.repository.CopyRepository;
import com.course.library.repository.LoanPolicyRepository;
import com.course.library.repository.LoanRepository;
import com.course.library.repository.MemberRepository;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Validator;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Borrowing and returning copies: the hard part of the project.
 *
 * <p>Each public method is one transaction. {@code @Stateless} EJB methods are already
 * transactional (REQUIRED); {@code @Transactional} states it explicitly, as the course asks.
 * Any {@link LibraryException} thrown here rolls the whole transaction back.
 */
@Stateless
public class LoanService {

    @Inject
    private CopyRepository copyRepository;

    @Inject
    private LoanRepository loanRepository;

    @Inject
    private MemberRepository memberRepository;

    @Inject
    private LoanPolicyRepository policyRepository;

    @Inject
    private Validator validator;

    private Clock clock = Clock.systemDefaultZone();

    public LoanService() {
    }

    /** For tests: wires real repositories that share one EntityManager. */
    public LoanService(CopyRepository copyRepository, LoanRepository loanRepository,
                       MemberRepository memberRepository, LoanPolicyRepository policyRepository,
                       Validator validator, Clock clock) {
        this.copyRepository = copyRepository;
        this.loanRepository = loanRepository;
        this.memberRepository = memberRepository;
        this.policyRepository = policyRepository;
        this.validator = validator;
        this.clock = clock;
    }

    /**
     * Lends a copy to a member. Steps, all in ONE transaction:
     * <ol>
     *   <li>lock the member row and check the member may borrow (active, under the limit);</li>
     *   <li>claim the copy with a conditional UPDATE (only if still AVAILABLE);</li>
     *   <li>create the loan.</li>
     * </ol>
     * If step 3 fails, the transaction rolls back and the copy is AVAILABLE again.
     * The claim is a single SQL statement, never "read status, then write", so two librarians
     * lending the same copy at the same moment get exactly one success and one
     * {@link CopyNotAvailableException}.
     */
    @Transactional
    public LoanDTO borrow(SessionUser actor, LoanRequest request) {
        Authz.requireStaff(actor);
        Validations.check(validator, request);

        // 1. Member checks. The row lock serialises checkouts for the same member,
        //    so two parallel borrows cannot both pass the max-loans check.
        Member member = memberRepository.findByIdForUpdate(request.memberId());
        if (member == null) {
            throw new NotFoundException("Member " + request.memberId() + " does not exist");
        }
        if (!Boolean.TRUE.equals(member.getActive())) {
            throw new ConflictException("Member " + member.getMemberNo() + " is deactivated and cannot borrow");
        }
        LoanPolicy policy = currentPolicy();
        long open = loanRepository.countOpenByMember(member.getId());
        if (open >= policy.getMaxActiveLoans()) {
            throw new ConflictException("Member " + member.getMemberNo() + " already has " + open
                    + " loans (limit " + policy.getMaxActiveLoans() + ")");
        }

        // 2. Claim the copy: check-and-set in one statement.
        int claimed = copyRepository.markOnLoanIfAvailable(request.copyId());
        if (claimed == 0) {
            Copy copy = copyRepository.findById(request.copyId());
            if (copy == null) {
                throw new NotFoundException("Copy " + request.copyId() + " does not exist");
            }
            throw new CopyNotAvailableException("Copy " + copy.getBarcode() + " is not available ("
                    + describe(copy.getStatus()) + ")");
        }

        // 3. Create the loan. The copy is loaded after the bulk UPDATE, so it is read fresh.
        Copy copy = copyRepository.findById(request.copyId());
        LocalDateTime now = LocalDateTime.now(clock);
        Loan loan = new Loan(copy, member, now, now.toLocalDate().plusDays(policy.getLoanDays()), actor.username());
        loanRepository.save(loan);

        return LoanDTO.from(loanRepository.findWithDetails(loan.getId()), today());
    }

    /** Web convenience: the checkout desk works with barcodes and member numbers. */
    @Transactional
    public LoanDTO borrowByCodes(SessionUser actor, String barcode, String memberNo) {
        Authz.requireStaff(actor);
        if (barcode == null || barcode.isBlank()) {
            throw ValidationException.of("barcode", "Scan or type a barcode");
        }
        if (memberNo == null || memberNo.isBlank()) {
            throw ValidationException.of("memberNo", "Select a member first");
        }
        Copy copy = copyRepository.findByBarcode(barcode.trim());
        if (copy == null) {
            throw new NotFoundException("No copy has barcode " + barcode.trim());
        }
        Member member = memberRepository.findByMemberNo(memberNo.trim());
        if (member == null) {
            throw new NotFoundException("No member has number " + memberNo.trim());
        }
        return borrow(actor, new LoanRequest(copy.getId(), member.getId()));
    }

    /**
     * Returns a loan. Idempotent: the loan is closed by a conditional UPDATE
     * ({@code WHERE returnedAt IS NULL}). Only the call that closes it puts the copy back
     * on the shelf; any later or concurrent call for the same loan changes nothing and is
     * told {@code alreadyReturned = true}.
     */
    @Transactional
    public ReturnResultDTO returnLoan(SessionUser actor, Long loanId) {
        Authz.requireStaff(actor);
        if (loanId == null) {
            throw ValidationException.of("loanId", "Loan id is required");
        }

        int closed = loanRepository.closeIfOpen(loanId, LocalDateTime.now(clock), actor.username());
        Loan loan = loanRepository.findWithDetails(loanId);
        if (loan == null) {
            throw new NotFoundException("Loan " + loanId + " does not exist");
        }
        if (closed == 0) {
            return new ReturnResultDTO(LoanDTO.from(loan, today()), true);
        }
        copyRepository.markAvailableIfOnLoan(loan.getCopy().getId());
        return new ReturnResultDTO(LoanDTO.from(loan, today()), false);
    }

    /** The open loan of a copy, found by barcode (return desk). */
    public LoanDTO findOpenLoanByBarcode(SessionUser actor, String barcode) {
        Authz.requireStaff(actor);
        if (barcode == null || barcode.isBlank()) {
            throw ValidationException.of("barcode", "Scan or type a barcode");
        }
        Copy copy = copyRepository.findByBarcode(barcode.trim());
        if (copy == null) {
            throw new NotFoundException("No copy has barcode " + barcode.trim());
        }
        Loan loan = loanRepository.findOpenByCopy(copy.getId());
        if (loan == null) {
            throw new ConflictException("Copy " + copy.getBarcode() + " is not on loan");
        }
        return LoanDTO.from(loan, today());
    }

    public LoanDTO getLoan(SessionUser actor, Long loanId) {
        Authz.requireStaff(actor);
        Loan loan = loanRepository.findWithDetails(loanId);
        if (loan == null) {
            throw new NotFoundException("Loan " + loanId + " does not exist");
        }
        return LoanDTO.from(loan, today());
    }

    public List<LoanDTO> loansOfMember(SessionUser actor, Long memberId) {
        Authz.requireStaff(actor);
        if (memberRepository.findById(memberId) == null) {
            throw new NotFoundException("Member " + memberId + " does not exist");
        }
        LocalDate today = today();
        return loanRepository.findByMember(memberId).stream().map(l -> LoanDTO.from(l, today)).toList();
    }

    public List<LoanDTO> overdueLoans(SessionUser actor) {
        Authz.requireStaff(actor);
        LocalDate today = today();
        return loanRepository.findOverdue(today).stream().map(l -> LoanDTO.from(l, today)).toList();
    }

    public List<LoanDTO> recentLoans(SessionUser actor, int limit) {
        Authz.requireStaff(actor);
        LocalDate today = today();
        return loanRepository.findRecent(limit).stream().map(l -> LoanDTO.from(l, today)).toList();
    }

    public long openLoanCount(SessionUser actor) {
        Authz.requireStaff(actor);
        return loanRepository.countOpen();
    }

    private LoanPolicy currentPolicy() {
        LoanPolicy policy = policyRepository.findCurrent();
        return policy != null ? policy : new LoanPolicy();
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private static String describe(CopyStatus status) {
        return switch (status) {
            case ON_LOAN -> "it is on loan";
            case LOST -> "it is marked lost";
            case AVAILABLE -> "it was just taken by another checkout";
        };
    }
}

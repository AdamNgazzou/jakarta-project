package com.course.library.service;

import com.course.library.dto.LoanDTO;
import com.course.library.dto.MemberDTO;
import jakarta.enterprise.context.SessionScoped;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The librarian's checkout desk, remembered across requests for one browser session.
 *
 * <p>{@code @SessionScoped}: a librarian selects a member once, then scans several copies,
 * each scan being a separate POST. The selected member and the loans made at this desk must
 * survive between those requests, and must belong to this librarian only. Request scope would
 * forget the member after every scan; application scope would share one desk between all
 * librarians. Session-scoped beans must be Serializable.
 */
@SessionScoped
public class CheckoutDesk implements Serializable {

    private static final int MAX_RECENT = 10;

    private MemberDTO selectedMember;
    private final List<LoanDTO> loansThisSession = new ArrayList<>();

    public void select(MemberDTO member) {
        this.selectedMember = member;
    }

    public void recordLoan(LoanDTO loan) {
        loansThisSession.add(0, loan);
        if (loansThisSession.size() > MAX_RECENT) {
            loansThisSession.remove(loansThisSession.size() - 1);
        }
    }

    public void clear() {
        selectedMember = null;
    }

    public MemberDTO getSelectedMember() {
        return selectedMember;
    }

    public List<LoanDTO> getLoansThisSession() {
        return Collections.unmodifiableList(loansThisSession);
    }
}

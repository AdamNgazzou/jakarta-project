package com.course.library.web;

import com.course.library.dto.LoanDTO;
import com.course.library.dto.MemberDTO;
import com.course.library.dto.SessionUser;
import com.course.library.service.CatalogService;
import com.course.library.service.CheckoutDesk;
import com.course.library.service.LibraryException;
import com.course.library.service.LoanService;
import com.course.library.service.MemberService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Checkout desk. Select a member once, then lend copies by barcode.
 * The selected member lives in the session-scoped {@link CheckoutDesk}.
 */
@WebServlet("/librarian/checkout")
public class CheckoutServlet extends HttpServlet {

    @Inject
    private LoanService loanService;

    @Inject
    private MemberService memberService;

    @Inject
    private CheckoutDesk desk;

    @Inject
    private CatalogService catalogService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long memberId = WebUtils.optionalLong(req, "memberId");
        if (memberId != null) { // coming from a member page: preselect that member
            desk.select(memberService.get(WebUtils.currentUser(req), memberId));
        }
        show(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser actor = WebUtils.currentUser(req);
        String action = req.getParameter("action");
        try {
            if ("selectMember".equals(action)) {
                desk.select(memberService.findByMemberNo(actor, req.getParameter("memberNo")));
            } else if ("borrow".equals(action)) {
                MemberDTO member = desk.getSelectedMember();
                LoanDTO loan = loanService.borrowByCodes(actor, req.getParameter("barcode"),
                        member == null ? null : member.memberNo());
                desk.recordLoan(loan);
                WebUtils.flash(req, "Lent " + loan.barcode() + " (" + loan.bookTitle() + ") to "
                        + loan.memberName() + ", due " + loan.dueDate());
            } else if ("clear".equals(action)) {
                desk.clear();
            }
        } catch (LibraryException e) {
            WebUtils.showFormErrors(req, resp, e);
            req.setAttribute("barcode", req.getParameter("barcode"));
            req.setAttribute("memberNo", req.getParameter("memberNo"));
            show(req, resp);
            return;
        }
        WebUtils.redirect(req, resp, "/librarian/checkout");
    }

    private void show(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("desk", desk);
        if (!desk.getLoansThisSession().isEmpty()) {
            // the shelf of the book lent last: shows the copy that just left as a gap
            Long bookId = desk.getLoansThisSession().get(0).bookId();
            req.setAttribute("shelfBook", catalogService.getBook(bookId));
            req.setAttribute("shelfCopies", catalogService.copiesOf(bookId));
        }
        WebUtils.forward(req, resp, "librarian/checkout.jsp");
    }
}

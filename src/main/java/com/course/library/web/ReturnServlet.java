package com.course.library.web;

import com.course.library.dto.LoanDTO;
import com.course.library.dto.ReturnResultDTO;
import com.course.library.dto.SessionUser;
import com.course.library.service.CatalogService;
import com.course.library.service.LibraryException;
import com.course.library.service.LoanService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Return desk. GET ?barcode= looks up the open loan; POST loanId returns it.
 * Returning is idempotent: a double submit or a colleague's simultaneous return is reported
 * as "already returned" and changes nothing.
 */
@WebServlet("/librarian/return")
public class ReturnServlet extends HttpServlet {

    @Inject
    private LoanService loanService;

    @Inject
    private CatalogService catalogService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String barcode = req.getParameter("barcode");
        if (barcode != null && !barcode.isBlank()) {
            req.setAttribute("barcode", barcode);
            try {
                LoanDTO loan = loanService.findOpenLoanByBarcode(WebUtils.currentUser(req), barcode);
                req.setAttribute("loan", loan);
                showShelf(req, loan.bookId());
            } catch (LibraryException e) {
                WebUtils.showFormErrors(req, resp, e);
            }
        } else if (req.getParameter("book") != null) {
            // after a return: the book's shelf with the copy standing back in its place
            showShelf(req, WebUtils.requireId(req, "book"));
        }
        WebUtils.forward(req, resp, "librarian/return.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser actor = WebUtils.currentUser(req);
        ReturnResultDTO result = loanService.returnLoan(actor, WebUtils.requireId(req, "loanId"));
        if (result.alreadyReturned()) {
            WebUtils.flash(req, "Copy " + result.loan().barcode() + " was already returned on "
                    + result.loan().returnedAt().toLocalDate() + " by " + result.loan().returnedBy()
                    + ". Nothing was changed.");
        } else {
            WebUtils.flash(req, "Returned " + result.loan().barcode() + " (" + result.loan().bookTitle()
                    + ") from " + result.loan().memberName()
                    + (result.loan().daysOverdue() > 0 ? ", " + result.loan().daysOverdue() + " day(s) late" : ""));
        }
        WebUtils.redirect(req, resp, "/librarian/return?book=" + result.loan().bookId());
    }

    private void showShelf(HttpServletRequest req, Long bookId) {
        req.setAttribute("shelfBook", catalogService.getBook(bookId));
        req.setAttribute("shelfCopies", catalogService.copiesOf(bookId));
    }
}

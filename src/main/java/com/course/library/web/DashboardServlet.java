package com.course.library.web;

import com.course.library.dto.SessionUser;
import com.course.library.service.LoanService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Librarian dashboard: overdue loans first, then the latest checkouts. */
@WebServlet("/librarian/dashboard")
public class DashboardServlet extends HttpServlet {

    @Inject
    private LoanService loanService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser actor = WebUtils.currentUser(req);
        req.setAttribute("overdue", loanService.overdueLoans(actor));
        req.setAttribute("recent", loanService.recentLoans(actor, 10));
        req.setAttribute("openCount", loanService.openLoanCount(actor));
        WebUtils.forward(req, resp, "librarian/dashboard.jsp");
    }
}

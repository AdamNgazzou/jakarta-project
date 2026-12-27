package com.course.library.web;

import com.course.library.dto.LoanPolicyForm;
import com.course.library.service.LibraryException;
import com.course.library.service.PolicyService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Admin: loan period and maximum number of open loans per member. */
@WebServlet("/admin/policy")
public class AdminPolicyServlet extends HttpServlet {

    @Inject
    private PolicyService policyService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("form", policyService.current());
        WebUtils.forward(req, resp, "admin/policy.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            LoanPolicyForm form = new LoanPolicyForm(WebUtils.optionalInt(req, "loanDays"),
                    WebUtils.optionalInt(req, "maxActiveLoans"));
            policyService.update(WebUtils.currentUser(req), form);
            WebUtils.flash(req, "Loan policy saved. New loans use it from now on.");
            WebUtils.redirect(req, resp, "/admin/policy");
        } catch (LibraryException e) {
            WebUtils.showFormErrors(req, resp, e);
            req.setAttribute("form", new LoanPolicyForm(null, null));
            req.setAttribute("rawLoanDays", req.getParameter("loanDays"));
            req.setAttribute("rawMaxActiveLoans", req.getParameter("maxActiveLoans"));
            WebUtils.forward(req, resp, "admin/policy.jsp");
        }
    }
}

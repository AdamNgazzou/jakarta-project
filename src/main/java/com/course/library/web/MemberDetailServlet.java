package com.course.library.web;

import com.course.library.dto.SessionUser;
import com.course.library.service.LoanService;
import com.course.library.service.MemberService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** One member and their full loan history. */
@WebServlet("/librarian/members/view")
public class MemberDetailServlet extends HttpServlet {

    @Inject
    private MemberService memberService;

    @Inject
    private LoanService loanService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser actor = WebUtils.currentUser(req);
        Long id = WebUtils.requireId(req, "id");
        req.setAttribute("member", memberService.get(actor, id));
        req.setAttribute("loans", loanService.loansOfMember(actor, id));
        WebUtils.forward(req, resp, "librarian/member.jsp");
    }
}

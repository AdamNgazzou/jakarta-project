package com.course.library.web;

import com.course.library.dto.MemberDTO;
import com.course.library.dto.MemberForm;
import com.course.library.dto.SessionUser;
import com.course.library.service.LibraryException;
import com.course.library.service.MemberService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Member lookup (GET ?q=) and registration (POST). */
@WebServlet("/librarian/members")
public class MembersServlet extends HttpServlet {

    @Inject
    private MemberService memberService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        show(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        MemberForm form = new MemberForm(req.getParameter("fullName"), req.getParameter("email"));
        try {
            MemberDTO member = memberService.register(WebUtils.currentUser(req), form);
            WebUtils.flash(req, "Registered " + member.fullName() + " as " + member.memberNo());
            WebUtils.redirect(req, resp, "/librarian/members/view?id=" + member.id());
        } catch (LibraryException e) {
            WebUtils.showFormErrors(req, resp, e);
            req.setAttribute("form", form);
            show(req, resp);
        }
    }

    private void show(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser actor = WebUtils.currentUser(req);
        String q = req.getParameter("q");
        req.setAttribute("q", q);
        req.setAttribute("members", memberService.search(actor, q));
        WebUtils.forward(req, resp, "librarian/members.jsp");
    }
}

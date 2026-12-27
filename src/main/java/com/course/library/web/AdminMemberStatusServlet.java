package com.course.library.web;

import com.course.library.service.MemberService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Admin: activate or deactivate a member. */
@WebServlet("/admin/members/status")
public class AdminMemberStatusServlet extends HttpServlet {

    @Inject
    private MemberService memberService;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long id = WebUtils.requireId(req, "id");
        boolean active = "true".equals(req.getParameter("active"));
        memberService.setActive(WebUtils.currentUser(req), id, active);
        WebUtils.flash(req, active ? "Member reactivated" : "Member deactivated: they can no longer borrow");
        WebUtils.redirect(req, resp, "/librarian/members/view?id=" + id);
    }
}

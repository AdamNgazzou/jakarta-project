package com.course.library.web;

import com.course.library.dto.SessionUser;
import com.course.library.dto.UserDTO;
import com.course.library.dto.UserForm;
import com.course.library.service.LibraryException;
import com.course.library.service.UserAdminService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Admin: staff accounts. POST action=create | enable | disable. */
@WebServlet("/admin/users")
public class AdminUsersServlet extends HttpServlet {

    @Inject
    private UserAdminService userAdminService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        show(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser actor = WebUtils.currentUser(req);
        String action = req.getParameter("action");
        if ("enable".equals(action) || "disable".equals(action)) {
            userAdminService.setEnabled(actor, WebUtils.requireId(req, "id"), "enable".equals(action));
            WebUtils.flash(req, "Account " + action + "d");
            WebUtils.redirect(req, resp, "/admin/users");
            return;
        }
        UserForm form = new UserForm(req.getParameter("username"), req.getParameter("password"), req.getParameter("role"));
        try {
            UserDTO user = userAdminService.create(actor, form);
            WebUtils.flash(req, "Account " + user.username() + " (" + user.role() + ") created");
            WebUtils.redirect(req, resp, "/admin/users");
        } catch (LibraryException e) {
            WebUtils.showFormErrors(req, resp, e);
            // never send the password back to the page
            req.setAttribute("form", new UserForm(form.username(), null, form.role()));
            show(req, resp);
        }
    }

    private void show(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("users", userAdminService.list(WebUtils.currentUser(req)));
        WebUtils.forward(req, resp, "admin/users.jsp");
    }
}

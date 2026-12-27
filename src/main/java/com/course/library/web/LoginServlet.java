package com.course.library.web;

import com.course.library.dto.SessionUser;
import com.course.library.service.AuthService;
import jakarta.servlet.http.HttpSession;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    @Inject
    private AuthService authService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (WebUtils.currentUser(req) != null) {
            WebUtils.redirect(req, resp, "/librarian/dashboard");
            return;
        }
        WebUtils.forward(req, resp, "login.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String username = req.getParameter("username");
        SessionUser user = authService.authenticate(username, req.getParameter("password"));
        if (user == null) {
            req.setAttribute("error", "Invalid username or password");
            req.setAttribute("username", username);
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            WebUtils.forward(req, resp, "login.jsp");
            return;
        }
        // Session fixation defence: throw away the pre-login session and start a fresh one,
        // so a session id planted before login is worthless afterwards.
        HttpSession old = req.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        HttpSession session = req.getSession(true);
        session.setAttribute(WebUtils.SESSION_USER, user);
        CsrfFilter.ensureToken(session);
        WebUtils.redirect(req, resp, "/librarian/dashboard");
    }
}

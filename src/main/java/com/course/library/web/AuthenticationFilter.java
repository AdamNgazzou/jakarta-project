package com.course.library.web;

import com.course.library.dto.SessionUser;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * First line of defence for the staff pages (mapped to /librarian/* and /admin/* in web.xml):
 * not logged in -> redirect to /login; logged in but not an admin on /admin/* -> 403.
 * The services check roles again (Authz), so a missing mapping here could not open a hole.
 */
public class AuthenticationFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        // getSession(false): checking login must never create a session for an anonymous visitor
        SessionUser user = WebUtils.currentUser(req);
        if (user == null || !user.isStaff()) {
            WebUtils.redirect(req, resp, "/login");
            return; // stop the chain
        }
        String path = req.getRequestURI().substring(req.getContextPath().length());
        if (path.startsWith("/admin/") && !user.isAdmin()) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Administrators only");
            return;
        }
        chain.doFilter(request, response);
    }
}

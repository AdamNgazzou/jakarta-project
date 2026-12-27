package com.course.library.rest;

import com.course.library.dto.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Reads the logged-in user for an API call from the same HTTP session the web pages use.
 * It only identifies the caller; the role decision is made in the service layer (Authz), so a
 * null user becomes 401 and a wrong role becomes 403 there, exactly as on the web side.
 */
final class ApiSession {

    static final String USER = "user";

    private ApiSession() {
    }

    static SessionUser currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false); // never create a session just to check
        return session == null ? null : (SessionUser) session.getAttribute(USER);
    }
}

package com.course.library.web;

import com.course.library.dto.SessionUser;
import com.course.library.service.ConflictException;
import com.course.library.service.LibraryException;
import com.course.library.service.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Small HTTP helpers shared by the servlets. No business logic lives here. */
public final class WebUtils {

    public static final String SESSION_USER = "user";
    public static final String FLASH = "flash";

    private WebUtils() {
    }

    /** The logged-in staff member, or null. Never creates a session. */
    public static SessionUser currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (SessionUser) session.getAttribute(SESSION_USER);
    }

    /** One-time message shown on the next page (after a redirect). Removed by header.jsp. */
    public static void flash(HttpServletRequest req, String message) {
        req.getSession().setAttribute(FLASH, message);
    }

    public static void redirect(HttpServletRequest req, HttpServletResponse resp, String path) throws IOException {
        resp.sendRedirect(req.getContextPath() + path);
    }

    public static void forward(HttpServletRequest req, HttpServletResponse resp, String view)
            throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/" + view).forward(req, resp);
    }

    /** A required numeric id parameter. Missing or non-numeric is a 400, not a stack trace. */
    public static Long requireId(HttpServletRequest req, String name) {
        Long id = optionalLong(req, name);
        if (id == null) {
            throw ValidationException.of(name, "Parameter '" + name + "' is required");
        }
        return id;
    }

    public static Long optionalLong(HttpServletRequest req, String name) {
        String raw = req.getParameter(name);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(raw.trim());
        } catch (NumberFormatException e) {
            throw ValidationException.of(name, "Must be a whole number");
        }
    }

    public static Integer optionalInt(HttpServletRequest req, String name) {
        Long value = optionalLong(req, name);
        if (value == null) {
            return null;
        }
        if (value > Integer.MAX_VALUE || value < Integer.MIN_VALUE) {
            throw ValidationException.of(name, "Number is out of range");
        }
        return value.intValue();
    }

    /**
     * Prepares a failed form for re-display: field errors go to {@code errors}, a general
     * message to {@code error}, and the response gets the matching status (400 or 409).
     */
    public static void showFormErrors(HttpServletRequest req, HttpServletResponse resp, LibraryException e) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (e instanceof ValidationException ve) {
            errors.putAll(ve.getFieldErrors());
        } else if (e instanceof ConflictException ce && ce.getField() != null) {
            errors.put(ce.getField(), ce.getMessage());
        } else {
            req.setAttribute("error", e.getMessage());
        }
        req.setAttribute("errors", errors);
        resp.setStatus(e.status());
    }
}

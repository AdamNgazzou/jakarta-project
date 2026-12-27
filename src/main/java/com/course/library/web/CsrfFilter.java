package com.course.library.web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * CSRF protection for the web pages (synchroniser token, Lab 6).
 * <ul>
 *   <li>GET of a page that shows a form: make sure the session holds a random token.
 *       JSPs embed it as {@code <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">}.</li>
 *   <li>Every POST: the submitted token must equal the session token, otherwise 403.</li>
 * </ul>
 * The JSON API (/api/*) is not covered here: it only accepts application/json bodies, which a
 * cross-site HTML form cannot send, and the session cookie is SameSite=Lax (see docs/security.md).
 */
public class CsrfFilter implements Filter {

    public static final String TOKEN = "csrfToken";
    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        String path = req.getRequestURI().substring(req.getContextPath().length());

        if (path.startsWith("/api/") || path.startsWith("/static/")) {
            chain.doFilter(request, response);
            return;
        }

        if ("POST".equalsIgnoreCase(req.getMethod())) {
            HttpSession session = req.getSession(false);
            String expected = session == null ? null : (String) session.getAttribute(TOKEN);
            String submitted = req.getParameter(TOKEN);
            if (expected == null || submitted == null || !constantTimeEquals(expected, submitted)) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "Your form expired or was not sent by this site. Reload the page and try again.");
                return;
            }
        } else if (needsToken(path)) {
            ensureToken(req.getSession());
        }
        chain.doFilter(request, response);
    }

    /** Pages that contain POST forms: the login page and every staff page. */
    private static boolean needsToken(String path) {
        return path.equals("/login") || path.startsWith("/librarian/") || path.startsWith("/admin/");
    }

    public static void ensureToken(HttpSession session) {
        if (session.getAttribute(TOKEN) == null) {
            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            session.setAttribute(TOKEN, Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
        }
    }

    private static boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}

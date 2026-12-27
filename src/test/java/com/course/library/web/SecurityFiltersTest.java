package com.course.library.web;

import com.course.library.dto.SessionUser;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The web-side guards: CSRF token check and the login/role filter. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SecurityFiltersTest {

    @Mock private HttpServletRequest req;
    @Mock private HttpServletResponse resp;
    @Mock private HttpSession session;
    @Mock private FilterChain chain;

    private void request(String method, String path) {
        when(req.getMethod()).thenReturn(method);
        when(req.getContextPath()).thenReturn("/library");
        when(req.getRequestURI()).thenReturn("/library" + path);
    }

    // ---------- CSRF ----------

    @Test
    void postWithoutTokenIsRejected() throws Exception {
        request("POST", "/librarian/checkout");
        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute("csrfToken")).thenReturn("secret-token");

        new CsrfFilter().doFilter(req, resp, chain);

        verify(resp).sendError(eq(403), anyString());
        verify(chain, never()).doFilter(req, resp);
    }

    @Test
    void postWithWrongTokenIsRejected() throws Exception {
        request("POST", "/librarian/return");
        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute("csrfToken")).thenReturn("secret-token");
        when(req.getParameter("csrfToken")).thenReturn("guessed-token");

        new CsrfFilter().doFilter(req, resp, chain);

        verify(resp).sendError(eq(403), anyString());
        verify(chain, never()).doFilter(req, resp);
    }

    @Test
    void postWithoutAnySessionIsRejected() throws Exception {
        request("POST", "/login");
        when(req.getSession(false)).thenReturn(null);
        when(req.getParameter("csrfToken")).thenReturn("anything");

        new CsrfFilter().doFilter(req, resp, chain);

        verify(resp).sendError(eq(403), anyString());
    }

    @Test
    void postWithMatchingTokenPasses() throws Exception {
        request("POST", "/librarian/return");
        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute("csrfToken")).thenReturn("secret-token");
        when(req.getParameter("csrfToken")).thenReturn("secret-token");

        new CsrfFilter().doFilter(req, resp, chain);

        verify(chain).doFilter(req, resp);
    }

    @Test
    void apiRequestsAreLeftToTheJsonOnlyRule() throws Exception {
        request("POST", "/api/loans");

        new CsrfFilter().doFilter(req, resp, chain);

        verify(chain).doFilter(req, resp);
    }

    // ---------- authentication / role ----------

    @Test
    void anonymousUserIsSentToLogin() throws Exception {
        request("GET", "/librarian/dashboard");
        when(req.getSession(false)).thenReturn(null);

        new AuthenticationFilter().doFilter(req, resp, chain);

        verify(resp).sendRedirect("/library/login");
        verify(chain, never()).doFilter(req, resp);
    }

    @Test
    void librarianIsForbiddenFromAdminPages() throws Exception {
        request("GET", "/admin/users");
        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(new SessionUser(1L, "lib", "LIBRARIAN"));

        new AuthenticationFilter().doFilter(req, resp, chain);

        verify(resp).sendError(eq(403), anyString());
        verify(chain, never()).doFilter(req, resp);
    }

    @Test
    void adminReachesAdminPages() throws Exception {
        request("GET", "/admin/users");
        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(new SessionUser(2L, "adm", "ADMIN"));

        new AuthenticationFilter().doFilter(req, resp, chain);

        verify(chain).doFilter(req, resp);
    }
}

package com.course.library.web;

import com.course.library.service.LibraryException;
import com.course.library.service.NotAuthenticatedException;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Turns business exceptions that escape a servlet into a controlled response:
 * 400/403/404/409 go to the error page with a readable message, 401 goes to the login page.
 * Anything else propagates to the container, which shows error.jsp (500) without a stack trace.
 * Servlets therefore stay thin: they do not each need try/catch for "not found".
 */
public class ErrorHandlingFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        try {
            chain.doFilter(request, response);
        } catch (ServletException | RuntimeException e) {
            LibraryException domain = findDomainException(e);
            if (domain == null || resp.isCommitted()) {
                throw e;
            }
            if (domain instanceof NotAuthenticatedException) {
                WebUtils.redirect(req, resp, "/login");
            } else {
                resp.sendError(domain.status(), domain.getMessage());
            }
        }
    }

    static LibraryException findDomainException(Throwable t) {
        while (t != null) {
            if (t instanceof LibraryException le) {
                return le;
            }
            t = t.getCause();
        }
        return null;
    }
}

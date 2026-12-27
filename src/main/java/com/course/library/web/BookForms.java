package com.course.library.web;

import com.course.library.dto.BookForm;
import com.course.library.service.ValidationException;
import jakarta.servlet.http.HttpServletRequest;

import java.util.LinkedHashMap;
import java.util.Map;

/** Reads the book form fields from a request (shared by the add and edit pages). */
final class BookForms {

    private BookForms() {
    }

    static BookForm read(HttpServletRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();
        Integer year = null;
        Long categoryId = null;
        try {
            year = WebUtils.optionalInt(req, "publicationYear");
        } catch (ValidationException e) {
            errors.putAll(e.getFieldErrors());
        }
        try {
            categoryId = WebUtils.optionalLong(req, "categoryId");
        } catch (ValidationException e) {
            errors.putAll(e.getFieldErrors());
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        return new BookForm(req.getParameter("title"), req.getParameter("author"), req.getParameter("isbn"),
                year, categoryId);
    }

    /** Best-effort copy of what the user typed, to refill the form after a parse error. */
    static BookForm readRaw(HttpServletRequest req) {
        return new BookForm(req.getParameter("title"), req.getParameter("author"), req.getParameter("isbn"),
                null, null);
    }
}

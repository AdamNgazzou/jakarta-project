package com.course.library.web;

import com.course.library.dto.CopyDTO;
import com.course.library.dto.CopyForm;
import com.course.library.dto.SessionUser;
import com.course.library.service.CatalogService;
import com.course.library.service.LibraryException;
import com.course.library.service.ValidationException;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Admin: add a copy to a book, or mark a copy lost. Always returns to the book's edit page. */
@WebServlet("/admin/copies")
public class AdminCopiesServlet extends HttpServlet {

    @Inject
    private CatalogService catalogService;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser actor = WebUtils.currentUser(req);
        Long bookId = WebUtils.requireId(req, "bookId");
        try {
            if ("lost".equals(req.getParameter("action"))) {
                catalogService.markCopyLost(actor, WebUtils.requireId(req, "copyId"));
                WebUtils.flash(req, "Copy marked lost");
            } else {
                CopyDTO copy = catalogService.addCopy(actor, bookId, new CopyForm(req.getParameter("barcode")));
                WebUtils.flash(req, "Added copy " + copy.barcode());
            }
        } catch (LibraryException e) {
            // Not a full form: report the message on the edit page after the redirect.
            WebUtils.flash(req, "Not done: " + e.getMessage()
                    + (e instanceof ValidationException ve ? " " + ve.getFieldErrors().values() : ""));
        }
        WebUtils.redirect(req, resp, "/admin/books/edit?id=" + bookId);
    }
}

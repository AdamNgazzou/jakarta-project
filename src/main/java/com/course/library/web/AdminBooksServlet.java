package com.course.library.web;

import com.course.library.dto.BookForm;
import com.course.library.dto.BookSummaryDTO;
import com.course.library.service.CatalogService;
import com.course.library.service.LibraryException;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Admin: list books and add a new one. */
@WebServlet("/admin/books")
public class AdminBooksServlet extends HttpServlet {

    @Inject
    private CatalogService catalogService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        show(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        BookForm form = null;
        try {
            form = BookForms.read(req);
            BookSummaryDTO book = catalogService.createBook(WebUtils.currentUser(req), form);
            WebUtils.flash(req, "Added \"" + book.title() + "\". Now add its copies.");
            WebUtils.redirect(req, resp, "/admin/books/edit?id=" + book.id());
        } catch (LibraryException e) {
            WebUtils.showFormErrors(req, resp, e);
            req.setAttribute("form", form != null ? form : BookForms.readRaw(req));
            show(req, resp);
        }
    }

    private void show(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("books", catalogService.search(req.getParameter("q"), null));
        req.setAttribute("categories", catalogService.categories());
        WebUtils.forward(req, resp, "admin/books.jsp");
    }
}

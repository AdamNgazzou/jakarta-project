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

/** Admin: edit a book and manage its copies. */
@WebServlet("/admin/books/edit")
public class AdminBookEditServlet extends HttpServlet {

    @Inject
    private CatalogService catalogService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long id = WebUtils.requireId(req, "id");
        BookSummaryDTO book = catalogService.getBook(id);
        req.setAttribute("form", new BookForm(book.title(), book.author(), book.isbn(), book.publicationYear(),
                book.categoryId()));
        show(req, resp, id);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long id = WebUtils.requireId(req, "id");
        BookForm form = null;
        try {
            form = BookForms.read(req);
            catalogService.updateBook(WebUtils.currentUser(req), id, form);
            WebUtils.flash(req, "Book saved");
            WebUtils.redirect(req, resp, "/admin/books/edit?id=" + id);
        } catch (LibraryException e) {
            WebUtils.showFormErrors(req, resp, e);
            req.setAttribute("form", form != null ? form : BookForms.readRaw(req));
            show(req, resp, id);
        }
    }

    private void show(HttpServletRequest req, HttpServletResponse resp, Long id) throws ServletException, IOException {
        req.setAttribute("book", catalogService.getBook(id));
        req.setAttribute("copies", catalogService.copiesOf(id));
        req.setAttribute("categories", catalogService.categories());
        WebUtils.forward(req, resp, "admin/book-edit.jsp");
    }
}

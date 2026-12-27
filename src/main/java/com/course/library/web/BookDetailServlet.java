package com.course.library.web;

import com.course.library.service.CatalogService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Public book page: the title and each physical copy with its status. */
@WebServlet("/catalog/book")
public class BookDetailServlet extends HttpServlet {

    @Inject
    private CatalogService catalogService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long id = WebUtils.requireId(req, "id");
        req.setAttribute("book", catalogService.getBook(id));
        req.setAttribute("copies", catalogService.copiesOf(id));
        WebUtils.forward(req, resp, "book.jsp");
    }
}

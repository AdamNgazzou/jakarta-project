package com.course.library.web;

import com.course.library.service.CatalogService;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Public catalogue search by title/author (q) and category. Also the home page. */
@WebServlet({"", "/catalog"})
public class CatalogServlet extends HttpServlet {

    @Inject
    private CatalogService catalogService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String q = req.getParameter("q");
        Long categoryId = WebUtils.optionalLong(req, "category");
        req.setAttribute("q", q);
        req.setAttribute("selectedCategory", categoryId);
        req.setAttribute("categories", catalogService.categories());
        req.setAttribute("books", catalogService.search(q, categoryId));
        WebUtils.forward(req, resp, "catalog.jsp");
    }
}

package com.course.library.web;

import com.course.library.dto.CategoryDTO;
import com.course.library.dto.CategoryForm;
import com.course.library.service.CatalogService;
import com.course.library.service.LibraryException;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/admin/categories")
public class AdminCategoriesServlet extends HttpServlet {

    @Inject
    private CatalogService catalogService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        show(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        CategoryForm form = new CategoryForm(req.getParameter("name"));
        try {
            CategoryDTO category = catalogService.createCategory(WebUtils.currentUser(req), form);
            WebUtils.flash(req, "Category \"" + category.name() + "\" created");
            WebUtils.redirect(req, resp, "/admin/categories");
        } catch (LibraryException e) {
            WebUtils.showFormErrors(req, resp, e);
            req.setAttribute("form", form);
            show(req, resp);
        }
    }

    private void show(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("categories", catalogService.categories());
        WebUtils.forward(req, resp, "admin/categories.jsp");
    }
}

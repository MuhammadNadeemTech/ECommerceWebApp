package com.shop.servlet;

import com.shop.dao.CategoryDAO;
import com.shop.util.Validator;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * ADMIN only:
 * POST   /api/admin/categories        add
 * PUT    /api/admin/categories/{id}   edit
 * DELETE /api/admin/categories/{id}   delete (only if it has no products)
 * (the list is GET /api/categories)
 */
@WebServlet("/api/admin/categories/*")
public class AdminCategoryServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private final CategoryDAO categoryDAO = new CategoryDAO();

    record CategoryRequest(String name, String description) {
    }

    @Override
    protected void handlePost(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        CategoryRequest body = readJson(req, CategoryRequest.class);
        categoryDAO.create(Validator.text(body.name(), "Category name", 2, 60),
                Validator.optionalText(body.description(), "Description", 255));
        sendJson(resp, 201, java.util.Map.of("message", "Category added."));
    }

    @Override
    protected void handlePut(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        CategoryRequest body = readJson(req, CategoryRequest.class);
        categoryDAO.update(pathId(req, 0), Validator.text(body.name(), "Category name", 2, 60),
                Validator.optionalText(body.description(), "Description", 255));
        sendMessage(resp, "Category updated.");
    }

    @Override
    protected void handleDelete(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        categoryDAO.delete(pathId(req, 0));
        sendMessage(resp, "Category deleted.");
    }
}

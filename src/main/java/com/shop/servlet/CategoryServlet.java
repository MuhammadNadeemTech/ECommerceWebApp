package com.shop.servlet;

import com.shop.dao.CategoryDAO;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Public: GET /api/categories */
@WebServlet("/api/categories")
public class CategoryServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private final CategoryDAO categoryDAO = new CategoryDAO();

    @Override
    protected void handleGet(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        sendOk(resp, categoryDAO.findAll());
    }
}

package com.shop.servlet;

import com.shop.dao.ProductDAO;
import com.shop.util.AppException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Public (no login needed):
 * GET /api/products?q=watch&category=1&sort=price_asc
 * GET /api/products/12
 */
@WebServlet("/api/products/*")
public class ProductServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private final ProductDAO productDAO = new ProductDAO();

    @Override
    protected void handleGet(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        if (pathParts(req).length == 0) {
            sendOk(resp, productDAO.search(req.getParameter("q"), intParam(req, "category"),
                    req.getParameter("sort"), true));
        } else {
            int id = pathId(req, 0);
            sendOk(resp, productDAO.findById(id, true)
                    .orElseThrow(() -> AppException.notFound("Product not found.")));
        }
    }
}

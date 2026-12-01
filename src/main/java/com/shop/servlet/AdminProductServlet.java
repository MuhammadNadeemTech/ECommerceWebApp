package com.shop.servlet;

import com.shop.dao.ProductDAO;
import com.shop.util.Validator;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.util.Map;

/**
 * ADMIN only - product CRUD:
 * GET    /api/admin/products?q=    all products (also hidden ones)
 * POST   /api/admin/products       add
 * PUT    /api/admin/products/{id}  edit
 * DELETE /api/admin/products/{id}  delete (or hide if it was ever ordered)
 */
@WebServlet("/api/admin/products/*")
public class AdminProductServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private final ProductDAO productDAO = new ProductDAO();

    record ProductRequest(Integer categoryId, String name, String description, BigDecimal price,
                          Integer stock, String imageUrl, Boolean active) {
    }

    @Override
    protected void handleGet(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        sendOk(resp, productDAO.search(req.getParameter("q"), intParam(req, "category"), "newest", false));
    }

    @Override
    protected void handlePost(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        int id = productDAO.create(validate(readJson(req, ProductRequest.class)));
        sendJson(resp, 201, Map.of("id", id, "message", "Product added."));
    }

    @Override
    protected void handlePut(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        int id = pathId(req, 0);
        productDAO.update(id, validate(readJson(req, ProductRequest.class)));
        sendMessage(resp, "Product updated.");
    }

    @Override
    protected void handleDelete(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String result = productDAO.deleteOrHide(pathId(req, 0));
        sendMessage(resp, result.equals("deleted")
                ? "Product deleted."
                : "This product is in old orders, so it was hidden from the shop instead of deleted.");
    }

    private ProductDAO.ProductInput validate(ProductRequest r) {
        String image = Validator.optionalText(r.imageUrl(), "Image URL", 255);
        // only allow images from our own site or https links (no "javascript:" etc.)
        if (image != null && !image.startsWith("images/") && !image.startsWith("https://")) {
            throw com.shop.util.AppException.badRequest("Image URL must start with images/ or https://");
        }
        return new ProductDAO.ProductInput(
                Validator.intRange(r.categoryId(), "Category", 1, Integer.MAX_VALUE),
                Validator.text(r.name(), "Product name", 2, 150),
                Validator.optionalText(r.description(), "Description", 2000),
                Validator.price(r.price()),
                Validator.intRange(r.stock(), "Stock", 0, 100000),
                image,
                r.active() == null || r.active());
    }
}

package com.shop.servlet;

import com.shop.dao.CartDAO;
import com.shop.model.User;
import com.shop.util.Validator;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Login needed (checked by SecurityFilter):
 * GET    /api/cart               the cart with totals
 * POST   /api/cart               add  {productId, quantity}
 * PUT    /api/cart/{productId}   set quantity {quantity}
 * DELETE /api/cart/{productId}   remove
 * Every call answers with the updated cart.
 */
@WebServlet("/api/cart/*")
public class CartServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private final CartDAO cartDAO = new CartDAO();

    record AddRequest(Integer productId, Integer quantity) {
    }

    record QuantityRequest(Integer quantity) {
    }

    @Override
    protected void handleGet(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        sendOk(resp, cartDAO.getCart(requireUser(req).id()));
    }

    @Override
    protected void handlePost(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User user = requireUser(req);
        AddRequest body = readJson(req, AddRequest.class);
        int productId = Validator.intRange(body.productId(), "Product", 1, Integer.MAX_VALUE);
        int qty = Validator.intRange(body.quantity() == null ? 1 : body.quantity(), "Quantity", 1, CartDAO.MAX_PER_PRODUCT);
        cartDAO.add(user.id(), productId, qty);
        sendOk(resp, cartDAO.getCart(user.id()));
    }

    @Override
    protected void handlePut(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User user = requireUser(req);
        int productId = pathId(req, 0);
        QuantityRequest body = readJson(req, QuantityRequest.class);
        int qty = Validator.intRange(body.quantity(), "Quantity", 1, CartDAO.MAX_PER_PRODUCT);
        cartDAO.updateQuantity(user.id(), productId, qty);
        sendOk(resp, cartDAO.getCart(user.id()));
    }

    @Override
    protected void handleDelete(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User user = requireUser(req);
        cartDAO.remove(user.id(), pathId(req, 0));
        sendOk(resp, cartDAO.getCart(user.id()));
    }
}

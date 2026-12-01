package com.shop.servlet;

import com.shop.dao.OrderDAO;
import com.shop.model.Order;
import com.shop.model.User;
import com.shop.util.AppException;
import com.shop.util.Validator;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;

/**
 * Login needed:
 * POST /api/orders/checkout       place an order from the cart
 * GET  /api/orders                my orders
 * GET  /api/orders/{id}           one order with items + tracking (owner or admin)
 * POST /api/orders/{id}/cancel    cancel a PENDING order
 */
@WebServlet("/api/orders/*")
public class OrderServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private final OrderDAO orderDAO = new OrderDAO();

    record CheckoutRequest(String shippingName, String shippingPhone, String shippingAddress, String city) {
    }

    @Override
    protected void handleGet(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User user = requireUser(req);
        if (pathParts(req).length == 0) {
            sendOk(resp, orderDAO.findByUser(user.id()));
            return;
        }
        Order order = orderDAO.findById(pathId(req, 0))
                .orElseThrow(() -> AppException.notFound("Order not found."));
        // a customer can only see his own orders
        if (order.userId() != user.id() && !user.isAdmin()) {
            throw AppException.notFound("Order not found.");
        }
        sendOk(resp, order);
    }

    @Override
    protected void handlePost(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User user = requireUser(req);
        String[] parts = pathParts(req);

        if (parts.length == 1 && parts[0].equals("checkout")) {
            CheckoutRequest body = readJson(req, CheckoutRequest.class);
            OrderDAO.ShippingInfo ship = new OrderDAO.ShippingInfo(
                    Validator.personName(body.shippingName(), "Name"),
                    Validator.phone(body.shippingPhone()),
                    Validator.text(body.shippingAddress(), "Address", 10, 255),
                    Validator.text(body.city(), "City", 2, 60));
            int orderId = orderDAO.placeOrder(user.id(), ship);
            sendJson(resp, 201, Map.of("orderId", orderId, "message", "Order placed successfully."));

        } else if (parts.length == 2 && parts[1].equals("cancel")) {
            orderDAO.cancelByCustomer(pathId(req, 0), user.id());
            sendMessage(resp, "Order cancelled.");

        } else {
            throw AppException.notFound("Not found.");
        }
    }
}

package com.shop.servlet;

import com.shop.dao.OrderDAO;
import com.shop.util.AppException;
import com.shop.util.Validator;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Set;

/**
 * ADMIN only:
 * GET /api/admin/orders?status=PENDING   all orders (optional status filter)
 * PUT /api/admin/orders/{id}/status      {status, note}
 */
@WebServlet("/api/admin/orders/*")
public class AdminOrderServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final Set<String> STATUSES = Set.of("PENDING", "CONFIRMED", "SHIPPED", "DELIVERED", "CANCELLED");
    private final OrderDAO orderDAO = new OrderDAO();

    record StatusRequest(String status, String note) {
    }

    @Override
    protected void handleGet(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String status = req.getParameter("status");
        if (status != null && !STATUSES.contains(status)) {
            status = null;   // unknown filter -> show all
        }
        sendOk(resp, orderDAO.findAll(status, 0));
    }

    @Override
    protected void handlePut(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String[] parts = pathParts(req);
        if (parts.length != 2 || !parts[1].equals("status")) {
            throw AppException.notFound("Not found.");
        }
        StatusRequest body = readJson(req, StatusRequest.class);
        String status = body.status() == null ? "" : body.status().trim().toUpperCase();
        if (!STATUSES.contains(status)) {
            throw AppException.badRequest("Unknown status.");
        }
        String note = Validator.optionalText(body.note(), "Note", 200);
        orderDAO.changeStatusByAdmin(pathId(req, 0), status, note == null ? "Updated by admin" : note);
        sendMessage(resp, "Order status changed to " + status + ".");
    }
}

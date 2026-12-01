package com.shop.servlet;

import com.shop.dao.DashboardDAO;
import com.shop.dao.OrderDAO;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;

/** ADMIN only: GET /api/admin/stats */
@WebServlet("/api/admin/stats")
public class AdminDashboardServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private final DashboardDAO dashboardDAO = new DashboardDAO();
    private final OrderDAO orderDAO = new OrderDAO();

    @Override
    protected void handleGet(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        Map<String, Object> stats = dashboardDAO.getStats();
        stats.put("recentOrders", orderDAO.findAll(null, 5));
        sendOk(resp, stats);
    }
}

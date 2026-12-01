package com.shop.dao;

import com.shop.util.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Numbers for the admin dashboard.
 */
public class DashboardDAO {

    public static final int LOW_STOCK_LIMIT = 5;

    public Map<String, Object> getStats() throws SQLException {
        Map<String, Object> stats = new LinkedHashMap<>();
        try (Connection con = DBConnection.getConnection()) {

            // 1) summary numbers in ONE query (sub-queries)
            String sql = """
                    SELECT
                      (SELECT COALESCE(SUM(total_amount), 0) FROM orders WHERE status <> 'CANCELLED') AS total_sales,
                      (SELECT COUNT(*) FROM orders)                                                  AS total_orders,
                      (SELECT COUNT(*) FROM orders WHERE status = 'PENDING')                         AS pending_orders,
                      (SELECT COUNT(*) FROM products WHERE is_active = 1)                            AS total_products,
                      (SELECT COUNT(*) FROM products WHERE is_active = 1 AND stock <= ?)             AS low_stock,
                      (SELECT COUNT(*) FROM users WHERE role = 'CUSTOMER')                           AS total_customers
                    """;
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, LOW_STOCK_LIMIT);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    stats.put("totalSales", rs.getBigDecimal("total_sales"));
                    stats.put("totalOrders", rs.getInt("total_orders"));
                    stats.put("pendingOrders", rs.getInt("pending_orders"));
                    stats.put("totalProducts", rs.getInt("total_products"));
                    stats.put("lowStock", rs.getInt("low_stock"));
                    stats.put("totalCustomers", rs.getInt("total_customers"));
                }
            }

            // 2) best sellers from the view vw_product_sales
            List<Map<String, Object>> top = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement("""
                    SELECT name, units_sold, revenue FROM vw_product_sales
                    WHERE units_sold > 0
                    ORDER BY units_sold DESC, revenue DESC
                    LIMIT 5
                    """);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("name", rs.getString("name"));
                    row.put("unitsSold", rs.getInt("units_sold"));
                    row.put("revenue", rs.getBigDecimal("revenue"));
                    top.add(row);
                }
            }
            stats.put("topProducts", top);

            // 3) products that are almost sold out
            List<Map<String, Object>> low = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT product_id, name, stock FROM products WHERE is_active = 1 AND stock <= ? ORDER BY stock, name")) {
                ps.setInt(1, LOW_STOCK_LIMIT);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> row = new LinkedHashMap<>();
                        row.put("id", rs.getInt("product_id"));
                        row.put("name", rs.getString("name"));
                        row.put("stock", rs.getInt("stock"));
                        low.add(row);
                    }
                }
            }
            stats.put("lowStockProducts", low);
        }
        return stats;
    }
}

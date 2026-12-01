package com.shop.dao;

import com.shop.model.Order;
import com.shop.model.OrderItem;
import com.shop.model.StatusHistory;
import com.shop.util.AppException;
import com.shop.util.DBConnection;
import com.shop.util.Pricing;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Orders: checkout, order history, tracking, cancel and admin status changes.
 *
 * Checkout and status changes use a DATABASE TRANSACTION:
 * either ALL steps are saved, or NONE (rollback). So we never get an order
 * without items, or stock that went down for an order that failed.
 */
public class OrderDAO {

    /** shipping details from the checkout form (already validated) */
    public record ShippingInfo(String name, String phone, String address, String city) {
    }

    /** which status can come next (order tracking flow) */
    private static final Map<String, Set<String>> NEXT_STATUS = Map.of(
            "PENDING", Set.of("CONFIRMED", "CANCELLED"),
            "CONFIRMED", Set.of("SHIPPED", "CANCELLED"),
            "SHIPPED", Set.of("DELIVERED"),
            "DELIVERED", Set.of(),
            "CANCELLED", Set.of());

    private static final String LIST_SELECT = """
            SELECT o.order_id, o.user_id, u.full_name, u.email, o.status, o.subtotal, o.shipping_fee,
                   o.total_amount, o.payment_method, o.shipping_name, o.shipping_phone,
                   o.shipping_address, o.city, o.order_date,
                   (SELECT COALESCE(SUM(oi.quantity), 0) FROM order_items oi WHERE oi.order_id = o.order_id) AS item_count
            FROM orders o
            JOIN users u ON u.user_id = o.user_id
            """;

    // =================================================================
    //  CHECKOUT (one transaction)
    // =================================================================

    /** Turns the user's cart into an order. Returns the new order id. */
    public int placeOrder(int userId, ShippingInfo ship) throws SQLException {
        Connection con = DBConnection.getConnection();
        try {
            con.setAutoCommit(false);   // ---- start transaction ----

            // 1) read the cart and LOCK the product rows (FOR UPDATE),
            //    so two customers can not buy the last item at the same time
            String cartSql = """
                    SELECT c.product_id, c.quantity, p.name, p.price, p.stock, p.is_active
                    FROM cart_items c
                    JOIN products p ON p.product_id = c.product_id
                    WHERE c.user_id = ?
                    FOR UPDATE
                    """;
            List<Object[]> lines = new ArrayList<>();   // productId, qty, name, price
            BigDecimal subtotal = BigDecimal.ZERO;

            try (PreparedStatement ps = con.prepareStatement(cartSql)) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int qty = rs.getInt("quantity");
                        String name = rs.getString("name");
                        BigDecimal price = rs.getBigDecimal("price");

                        // 2) check every product is still available
                        if (!rs.getBoolean("is_active")) {
                            throw AppException.badRequest("\"" + name + "\" is no longer available. Please remove it from your cart.");
                        }
                        if (rs.getInt("stock") < qty) {
                            throw AppException.badRequest("Only " + rs.getInt("stock") + " of \"" + name
                                    + "\" left in stock. Please update your cart.");
                        }
                        lines.add(new Object[]{rs.getInt("product_id"), qty, name, price});
                        subtotal = subtotal.add(price.multiply(BigDecimal.valueOf(qty)));
                    }
                }
            }
            if (lines.isEmpty()) {
                throw AppException.badRequest("Your cart is empty.");
            }

            // 3) create the order
            BigDecimal shipping = Pricing.shippingFor(subtotal);
            int orderId;
            String orderSql = """
                    INSERT INTO orders (user_id, subtotal, shipping_fee, total_amount,
                                        shipping_name, shipping_phone, shipping_address, city)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """;
            try (PreparedStatement ps = con.prepareStatement(orderSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, userId);
                ps.setBigDecimal(2, subtotal);
                ps.setBigDecimal(3, shipping);
                ps.setBigDecimal(4, subtotal.add(shipping));
                ps.setString(5, ship.name());
                ps.setString(6, ship.phone());
                ps.setString(7, ship.address());
                ps.setString(8, ship.city());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    orderId = keys.getInt(1);
                }
            }

            // 4) save the order items (name + price copied) and 5) reduce stock
            String itemSql = "INSERT INTO order_items (order_id, product_id, product_name, unit_price, quantity) VALUES (?, ?, ?, ?, ?)";
            String stockSql = "UPDATE products SET stock = stock - ? WHERE product_id = ? AND stock >= ?";
            try (PreparedStatement items = con.prepareStatement(itemSql);
                 PreparedStatement stock = con.prepareStatement(stockSql)) {
                for (Object[] line : lines) {
                    items.setInt(1, orderId);
                    items.setInt(2, (Integer) line[0]);
                    items.setString(3, (String) line[2]);
                    items.setBigDecimal(4, (BigDecimal) line[3]);
                    items.setInt(5, (Integer) line[1]);
                    items.addBatch();

                    stock.setInt(1, (Integer) line[1]);
                    stock.setInt(2, (Integer) line[0]);
                    stock.setInt(3, (Integer) line[1]);
                    stock.addBatch();
                }
                items.executeBatch();
                for (int changed : stock.executeBatch()) {
                    if (changed == 0) {
                        throw AppException.badRequest("Stock changed while placing the order. Please try again.");
                    }
                }
            }

            // 6) empty the cart
            try (PreparedStatement ps = con.prepareStatement("DELETE FROM cart_items WHERE user_id = ?")) {
                ps.setInt(1, userId);
                ps.executeUpdate();
            }

            con.commit();   // ---- everything worked: save ----
            return orderId;

        } catch (SQLException | RuntimeException e) {
            con.rollback(); // ---- something failed: undo everything ----
            throw e;
        } finally {
            con.setAutoCommit(true);
            con.close();
        }
    }

    // =================================================================
    //  READ
    // =================================================================

    public List<Order> findByUser(int userId) throws SQLException {
        return list(LIST_SELECT + " WHERE o.user_id = ? ORDER BY o.order_date DESC, o.order_id DESC", userId);
    }

    /** admin: all orders, or only one status. limit 0 = no limit */
    public List<Order> findAll(String status, int limit) throws SQLException {
        String sql = LIST_SELECT
                + (status == null ? "" : " WHERE o.status = ?")
                + " ORDER BY o.order_date DESC, o.order_id DESC"
                + (limit > 0 ? " LIMIT " + limit : "");
        return status == null ? list(sql) : list(sql, status);
    }

    /** one order with its items and tracking history */
    public Optional<Order> findById(int orderId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            Order base;
            try (PreparedStatement ps = con.prepareStatement(LIST_SELECT + " WHERE o.order_id = ?")) {
                ps.setInt(1, orderId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    base = map(rs, List.of(), List.of());
                }
            }

            List<OrderItem> items = new ArrayList<>();
            String itemSql = """
                    SELECT oi.product_id, oi.product_name, oi.unit_price, oi.quantity, oi.line_total, p.image_url
                    FROM order_items oi
                    JOIN products p ON p.product_id = oi.product_id
                    WHERE oi.order_id = ?
                    ORDER BY oi.order_item_id
                    """;
            try (PreparedStatement ps = con.prepareStatement(itemSql)) {
                ps.setInt(1, orderId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        items.add(new OrderItem(rs.getInt("product_id"), rs.getString("product_name"),
                                rs.getBigDecimal("unit_price"), rs.getInt("quantity"),
                                rs.getBigDecimal("line_total"), rs.getString("image_url")));
                    }
                }
            }

            List<StatusHistory> history = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT status, note, changed_at FROM order_status_history WHERE order_id = ? ORDER BY changed_at, history_id")) {
                ps.setInt(1, orderId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        history.add(new StatusHistory(rs.getString("status"), rs.getString("note"),
                                rs.getTimestamp("changed_at").toLocalDateTime()));
                    }
                }
            }

            return Optional.of(new Order(base.id(), base.userId(), base.customerName(), base.customerEmail(),
                    base.status(), base.subtotal(), base.shippingFee(), base.totalAmount(), base.paymentMethod(),
                    base.shippingName(), base.shippingPhone(), base.shippingAddress(), base.city(),
                    base.orderDate(), base.itemCount(), items, history));
        }
    }

    // =================================================================
    //  STATUS CHANGES (one transaction each)
    // =================================================================

    /** Customer can cancel only while the order is PENDING. */
    public void cancelByCustomer(int orderId, int userId) throws SQLException {
        changeStatus(orderId, userId, "CANCELLED", "Cancelled by customer", true);
    }

    /** Admin moves the order forward, e.g. CONFIRMED -> SHIPPED. */
    public void changeStatusByAdmin(int orderId, String newStatus, String note) throws SQLException {
        changeStatus(orderId, null, newStatus, note, false);
    }

    private void changeStatus(int orderId, Integer ownerId, String newStatus, String note,
                              boolean customerCancel) throws SQLException {
        Connection con = DBConnection.getConnection();
        try {
            con.setAutoCommit(false);

            // lock the order row while we change it
            String current;
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT status, user_id FROM orders WHERE order_id = ? FOR UPDATE")) {
                ps.setInt(1, orderId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || (ownerId != null && rs.getInt("user_id") != ownerId)) {
                        throw AppException.notFound("Order not found.");
                    }
                    current = rs.getString("status");
                }
            }

            if (customerCancel && !"PENDING".equals(current)) {
                throw AppException.badRequest("Only pending orders can be cancelled. This order is " + current + ".");
            }
            if (!NEXT_STATUS.getOrDefault(current, Set.of()).contains(newStatus)) {
                throw AppException.badRequest("Can not change status from " + current + " to " + newStatus + ".");
            }

            // a cancelled order puts the items back in stock
            if ("CANCELLED".equals(newStatus)) {
                try (PreparedStatement ps = con.prepareStatement("""
                        UPDATE products p
                        JOIN order_items oi ON oi.product_id = p.product_id
                        SET p.stock = p.stock + oi.quantity
                        WHERE oi.order_id = ?
                        """)) {
                    ps.setInt(1, orderId);
                    ps.executeUpdate();
                }
            }

            // the trigger trg_orders_after_update reads @status_note for the history row
            try (PreparedStatement ps = con.prepareStatement("SET @status_note = ?")) {
                ps.setString(1, note);
                ps.execute();
            }
            try (PreparedStatement ps = con.prepareStatement("UPDATE orders SET status = ? WHERE order_id = ?")) {
                ps.setString(1, newStatus);
                ps.setInt(2, orderId);
                ps.executeUpdate();
            }
            try (Statement st = con.createStatement()) {
                st.execute("SET @status_note = NULL");
            }

            con.commit();
        } catch (SQLException | RuntimeException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
            con.close();
        }
    }

    // ---------- helpers ----------

    private List<Order> list(String sql, Object... params) throws SQLException {
        List<Order> orders = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    orders.add(map(rs, List.of(), List.of()));
                }
            }
        }
        return orders;
    }

    private static Order map(ResultSet rs, List<OrderItem> items, List<StatusHistory> history) throws SQLException {
        return new Order(rs.getInt("order_id"), rs.getInt("user_id"), rs.getString("full_name"),
                rs.getString("email"), rs.getString("status"), rs.getBigDecimal("subtotal"),
                rs.getBigDecimal("shipping_fee"), rs.getBigDecimal("total_amount"),
                rs.getString("payment_method"), rs.getString("shipping_name"), rs.getString("shipping_phone"),
                rs.getString("shipping_address"), rs.getString("city"),
                rs.getTimestamp("order_date").toLocalDateTime(), rs.getInt("item_count"), items, history);
    }
}

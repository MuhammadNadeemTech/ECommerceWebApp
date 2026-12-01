package com.shop.dao;

import com.shop.model.Cart;
import com.shop.model.CartItem;
import com.shop.util.AppException;
import com.shop.util.DBConnection;
import com.shop.util.Pricing;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * The cart is saved in the cart_items table (one row per user + product).
 */
public class CartDAO {

    public static final int MAX_PER_PRODUCT = 10;

    public Cart getCart(int userId) throws SQLException {
        String sql = """
                SELECT p.product_id, p.name, p.price, p.image_url, p.stock, p.is_active, c.quantity
                FROM cart_items c
                JOIN products p ON p.product_id = c.product_id
                WHERE c.user_id = ?
                ORDER BY c.added_at, c.cart_item_id
                """;
        List<CartItem> items = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        int count = 0;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int qty = rs.getInt("quantity");
                    int stock = rs.getInt("stock");
                    BigDecimal price = rs.getBigDecimal("price");
                    BigDecimal line = price.multiply(BigDecimal.valueOf(qty));
                    // "available" = can be bought right now
                    boolean available = rs.getBoolean("is_active") && stock >= qty;

                    items.add(new CartItem(rs.getInt("product_id"), rs.getString("name"), price,
                            rs.getString("image_url"), qty, stock, available, line));
                    subtotal = subtotal.add(line);
                    count += qty;
                }
            }
        }
        BigDecimal shipping = Pricing.shippingFor(subtotal);
        return new Cart(items, count, subtotal, shipping, subtotal.add(shipping));
    }

    /** Add to cart. If the product is already in the cart, the quantity goes up. */
    public void add(int userId, int productId, int quantity) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            int stock = activeStock(con, productId);
            int current = currentQuantity(con, userId, productId);
            int wanted = current + quantity;
            checkQuantity(wanted, stock, current);

            // insert a new row, or update the existing row (one row per user + product)
            String sql = """
                    INSERT INTO cart_items (user_id, product_id, quantity) VALUES (?, ?, ?)
                    ON DUPLICATE KEY UPDATE quantity = VALUES(quantity)
                    """;
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.setInt(2, productId);
                ps.setInt(3, wanted);
                ps.executeUpdate();
            }
        }
    }

    /** Change the quantity of a product that is already in the cart. */
    public void updateQuantity(int userId, int productId, int quantity) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            int stock = activeStock(con, productId);
            checkQuantity(quantity, stock, 0);
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE cart_items SET quantity = ? WHERE user_id = ? AND product_id = ?")) {
                ps.setInt(1, quantity);
                ps.setInt(2, userId);
                ps.setInt(3, productId);
                if (ps.executeUpdate() == 0) {
                    throw AppException.notFound("This product is not in your cart.");
                }
            }
        }
    }

    public void remove(int userId, int productId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM cart_items WHERE user_id = ? AND product_id = ?")) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            ps.executeUpdate();
        }
    }

    // ---------- helpers ----------

    private int activeStock(Connection con, int productId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT stock FROM products WHERE product_id = ? AND is_active = 1")) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw AppException.notFound("This product is not available.");
                }
                return rs.getInt("stock");
            }
        }
    }

    private int currentQuantity(Connection con, int userId, int productId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT quantity FROM cart_items WHERE user_id = ? AND product_id = ?")) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("quantity") : 0;
            }
        }
    }

    private void checkQuantity(int wanted, int stock, int alreadyInCart) {
        if (stock == 0) {
            throw AppException.badRequest("Sorry, this product is out of stock.");
        }
        if (wanted > stock) {
            String extra = alreadyInCart > 0 ? " You already have " + alreadyInCart + " in your cart." : "";
            throw AppException.badRequest("Only " + stock + " left in stock." + extra);
        }
        if (wanted > MAX_PER_PRODUCT) {
            throw AppException.badRequest("You can buy at most " + MAX_PER_PRODUCT + " of one product.");
        }
    }
}

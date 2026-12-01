package com.shop.dao;

import com.shop.model.Product;
import com.shop.util.AppException;
import com.shop.util.DBConnection;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ProductDAO {

    /** data from the Add/Edit Product form (already validated) */
    public record ProductInput(int categoryId, String name, String description, BigDecimal price,
                               int stock, String imageUrl, boolean active) {
    }

    private static final String SELECT = """
            SELECT p.product_id, p.category_id, c.name AS category_name, p.name, p.description,
                   p.price, p.stock, p.image_url, p.is_active
            FROM products p
            JOIN categories c ON c.category_id = p.category_id
            """;

    // ORDER BY can not use a ? placeholder, so we only allow these fixed values (no SQL injection)
    private static final Map<String, String> SORTS = Map.of(
            "newest", "p.created_at DESC, p.product_id DESC",
            "price_asc", "p.price ASC",
            "price_desc", "p.price DESC",
            "name", "p.name ASC");

    /**
     * Search products.
     * q          = text in name or description (null = all)
     * categoryId = null for all categories
     * sort       = newest / price_asc / price_desc / name
     * onlyActive = true for customers, false for the admin
     */
    public List<Product> search(String q, Integer categoryId, String sort, boolean onlyActive) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();

        if (onlyActive) {
            sql.append(" AND p.is_active = 1");
        }
        if (q != null && !q.isBlank()) {
            sql.append(" AND (p.name LIKE ? OR p.description LIKE ?)");
            params.add("%" + q.trim() + "%");
            params.add("%" + q.trim() + "%");
        }
        if (categoryId != null) {
            sql.append(" AND p.category_id = ?");
            params.add(categoryId);
        }
        // Map.of(...) does not allow null keys, so check for null first
        String orderBy = (sort == null) ? null : SORTS.get(sort);
        sql.append(" ORDER BY ").append(orderBy != null ? orderBy : SORTS.get("newest"));

        List<Product> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public Optional<Product> findById(int id, boolean onlyActive) throws SQLException {
        String sql = SELECT + " WHERE p.product_id = ?" + (onlyActive ? " AND p.is_active = 1" : "");
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public int create(ProductInput in) throws SQLException {
        String sql = """
                INSERT INTO products (category_id, name, description, price, stock, image_url, is_active)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            fill(ps, in);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw AppException.badRequest("Selected category does not exist.");
        }
    }

    public void update(int id, ProductInput in) throws SQLException {
        String sql = """
                UPDATE products
                SET category_id = ?, name = ?, description = ?, price = ?, stock = ?, image_url = ?, is_active = ?
                WHERE product_id = ?
                """;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            fill(ps, in);
            ps.setInt(8, id);
            if (ps.executeUpdate() == 0) {
                throw AppException.notFound("Product not found.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw AppException.badRequest("Selected category does not exist.");
        }
    }

    /**
     * A product that was ever ordered can not be deleted (old orders need it),
     * so we HIDE it instead. A product that was never ordered is deleted.
     * Returns "deleted" or "hidden".
     */
    public String deleteOrHide(int id) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            boolean ordered;
            try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM order_items WHERE product_id = ? LIMIT 1")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    ordered = rs.next();
                }
            }
            String sql = ordered
                    ? "UPDATE products SET is_active = 0 WHERE product_id = ?"
                    : "DELETE FROM products WHERE product_id = ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, id);
                if (ps.executeUpdate() == 0) {
                    throw AppException.notFound("Product not found.");
                }
            }
            return ordered ? "hidden" : "deleted";
        }
    }

    private static void fill(PreparedStatement ps, ProductInput in) throws SQLException {
        ps.setInt(1, in.categoryId());
        ps.setString(2, in.name());
        ps.setString(3, in.description());
        ps.setBigDecimal(4, in.price());
        ps.setInt(5, in.stock());
        ps.setString(6, in.imageUrl());
        ps.setBoolean(7, in.active());
    }

    private static Product map(ResultSet rs) throws SQLException {
        return new Product(rs.getInt("product_id"), rs.getInt("category_id"), rs.getString("category_name"),
                rs.getString("name"), rs.getString("description"), rs.getBigDecimal("price"),
                rs.getInt("stock"), rs.getString("image_url"), rs.getBoolean("is_active"));
    }
}

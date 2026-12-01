package com.shop.dao;

import com.shop.model.Category;
import com.shop.util.AppException;
import com.shop.util.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CategoryDAO {

    /** all categories with the number of active products in each */
    public List<Category> findAll() throws SQLException {
        String sql = """
                SELECT c.category_id, c.name, c.description,
                       COUNT(p.product_id) AS product_count
                FROM categories c
                LEFT JOIN products p ON p.category_id = c.category_id AND p.is_active = 1
                GROUP BY c.category_id, c.name, c.description
                ORDER BY c.name
                """;
        List<Category> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Category(rs.getInt("category_id"), rs.getString("name"),
                        rs.getString("description"), rs.getInt("product_count")));
            }
        }
        return list;
    }

    public void create(String name, String description) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("INSERT INTO categories (name, description) VALUES (?, ?)")) {
            ps.setString(1, name);
            ps.setString(2, description);
            ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new AppException(409, "A category named \"" + name + "\" already exists.");
        }
    }

    public void update(int id, String name, String description) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE categories SET name = ?, description = ? WHERE category_id = ?")) {
            ps.setString(1, name);
            ps.setString(2, description);
            ps.setInt(3, id);
            if (ps.executeUpdate() == 0) {
                throw AppException.notFound("Category not found.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new AppException(409, "A category named \"" + name + "\" already exists.");
        }
    }

    /** The foreign key stops deleting a category that still has products. */
    public void delete(int id) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM categories WHERE category_id = ?")) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw AppException.notFound("Category not found.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new AppException(409, "This category still has products. Move or delete them first.");
        }
    }
}

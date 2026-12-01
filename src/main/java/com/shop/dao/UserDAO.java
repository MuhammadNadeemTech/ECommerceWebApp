package com.shop.dao;

import com.shop.model.User;
import com.shop.util.DBConnection;
import java.sql.*;
import java.util.Optional;

/**
 * SQL for the users table. Every query uses PreparedStatement (? placeholders),
 * which stops SQL injection.
 */
public class UserDAO {

    /** user + saved password hash, only used for login */
    public record Account(User user, String passwordHash) {
    }

    public Optional<Account> findByEmail(String email) throws SQLException {
        String sql = "SELECT user_id, full_name, email, phone, role, password_hash FROM users WHERE email = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Account(map(rs), rs.getString("password_hash")));
                }
                return Optional.empty();
            }
        }
    }

    public boolean emailExists(String email) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT 1 FROM users WHERE email = ?")) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** New users are always CUSTOMERs. Returns the saved user with its new id. */
    public User createCustomer(String fullName, String email, String phone, String passwordHash) throws SQLException {
        String sql = "INSERT INTO users (full_name, email, phone, password_hash, role) VALUES (?, ?, ?, ?, 'CUSTOMER')";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, fullName);
            ps.setString(2, email);
            ps.setString(3, phone);
            ps.setString(4, passwordHash);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return new User(keys.getInt(1), fullName, email, phone, "CUSTOMER");
            }
        }
    }

    private static User map(ResultSet rs) throws SQLException {
        return new User(rs.getInt("user_id"), rs.getString("full_name"), rs.getString("email"),
                rs.getString("phone"), rs.getString("role"));
    }
}

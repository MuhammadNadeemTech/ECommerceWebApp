package com.shop.model;

/** A logged-in user (no password here). role = CUSTOMER or ADMIN */
public record User(int id, String fullName, String email, String phone, String role) {

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}

package com.shop.util;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/**
 * Server-side input checks. Every method returns the clean value
 * or throws AppException(400) with a message for the user.
 * (The browser also checks, but the server must never trust the browser.)
 */
public final class Validator {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE = Pattern.compile("^03\\d{2}-?\\d{7}$");
    private static final Pattern NAME = Pattern.compile("^[A-Za-z][A-Za-z .'-]{1,99}$");

    private Validator() {
    }

    /** required text, trimmed, with a max length */
    public static String text(String value, String field, int min, int max) {
        String v = (value == null) ? "" : value.trim();
        if (v.length() < min) {
            throw AppException.badRequest(min <= 1 ? field + " is required." : field + " must be at least " + min + " characters.");
        }
        if (v.length() > max) {
            throw AppException.badRequest(field + " can not be more than " + max + " characters.");
        }
        return v;
    }

    /** optional text: empty becomes null */
    public static String optionalText(String value, String field, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return text(value, field, 1, max);
    }

    public static String personName(String value, String field) {
        String v = text(value, field, 2, 100);
        if (!NAME.matcher(v).matches()) {
            throw AppException.badRequest(field + " can only have letters and spaces.");
        }
        return v;
    }

    public static String email(String value) {
        String v = text(value, "Email", 1, 120).toLowerCase();
        if (!EMAIL.matcher(v).matches()) {
            throw AppException.badRequest("Please enter a valid email address.");
        }
        return v;
    }

    /** accepts 03001234567 or 0300-1234567, always returns 0300-1234567 */
    public static String phone(String value) {
        String v = text(value, "Phone", 1, 15).replace(" ", "");
        if (!PHONE.matcher(v).matches()) {
            throw AppException.badRequest("Phone must look like 0300-1234567.");
        }
        return v.contains("-") ? v : v.substring(0, 4) + "-" + v.substring(4);
    }

    public static String password(String value) {
        if (value == null || value.length() < 6) {
            throw AppException.badRequest("Password must be at least 6 characters.");
        }
        if (value.length() > 64) {
            throw AppException.badRequest("Password can not be more than 64 characters.");
        }
        return value;
    }

    public static int intRange(Integer value, String field, int min, int max) {
        if (value == null) {
            throw AppException.badRequest(field + " is required.");
        }
        if (value < min || value > max) {
            throw AppException.badRequest(field + " must be between " + min + " and " + max + ".");
        }
        return value;
    }

    public static BigDecimal price(BigDecimal value) {
        if (value == null || value.compareTo(BigDecimal.ONE) < 0) {
            throw AppException.badRequest("Price must be at least Rs 1.");
        }
        if (value.compareTo(new BigDecimal("10000000")) > 0) {
            throw AppException.badRequest("Price is too high.");
        }
        return value.setScale(2, java.math.RoundingMode.HALF_UP);
    }
}

package com.shop.util;

/**
 * An error we expect, with an HTTP status and a message for the user.
 * Example: new AppException(400, "Only 3 left in stock")
 * BaseServlet turns it into JSON: {"error": "..."}
 */
public class AppException extends RuntimeException {

    private static final long serialVersionUID = 1L;
    private final int status;

    public AppException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }

    public static AppException badRequest(String message) {
        return new AppException(400, message);
    }

    public static AppException notFound(String message) {
        return new AppException(404, message);
    }
}

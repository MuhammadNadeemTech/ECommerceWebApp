package com.shop.servlet;

import com.google.gson.JsonParseException;
import com.shop.model.User;
import com.shop.util.AppException;
import com.shop.util.JsonUtil;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Parent class of all API servlets.
 *  - reads JSON from the request and writes JSON to the response
 *  - turns errors into JSON like {"error": "message"} with the right HTTP status
 * Child servlets override handleGet / handlePost / handlePut / handleDelete.
 */
public abstract class BaseServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(BaseServlet.class.getName());
    public static final String SESSION_USER = "user";

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        try {
            switch (req.getMethod()) {
                case "GET" -> handleGet(req, resp);
                case "POST" -> handlePost(req, resp);
                case "PUT" -> handlePut(req, resp);
                case "DELETE" -> handleDelete(req, resp);
                default -> sendError(resp, 405, "Method not allowed.");
            }
        } catch (AppException e) {
            sendError(resp, e.getStatus(), e.getMessage());
        } catch (JsonParseException | NumberFormatException e) {
            sendError(resp, 400, "Invalid request data.");
        } catch (Exception e) {
            // unexpected error: log details on the server, show a simple message to the user
            LOG.log(Level.SEVERE, "Error in " + req.getMethod() + " " + req.getRequestURI(), e);
            sendError(resp, 500, "Something went wrong on the server. Please try again.");
        }
    }

    // by default every method is "not allowed"; child classes override what they support
    protected void handleGet(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        sendError(resp, 405, "Method not allowed.");
    }

    protected void handlePost(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        sendError(resp, 405, "Method not allowed.");
    }

    protected void handlePut(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        sendError(resp, 405, "Method not allowed.");
    }

    protected void handleDelete(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        sendError(resp, 405, "Method not allowed.");
    }

    // ---------- JSON helpers ----------

    protected <T> T readJson(HttpServletRequest req, Class<T> type) throws IOException {
        T body = JsonUtil.GSON.fromJson(req.getReader(), type);
        if (body == null) {
            throw AppException.badRequest("Request body is missing.");
        }
        return body;
    }

    protected void sendJson(HttpServletResponse resp, int status, Object data) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(JsonUtil.GSON.toJson(data));
    }

    protected void sendOk(HttpServletResponse resp, Object data) throws IOException {
        sendJson(resp, 200, data);
    }

    protected void sendMessage(HttpServletResponse resp, String message) throws IOException {
        sendJson(resp, 200, Map.of("message", message));
    }

    protected void sendError(HttpServletResponse resp, int status, String message) throws IOException {
        sendJson(resp, status, Map.of("error", message));
    }

    // ---------- session + URL helpers ----------

    /** logged-in user, or null */
    protected User currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return (session == null) ? null : (User) session.getAttribute(SESSION_USER);
    }

    /** logged-in user; the SecurityFilter already checked this for protected URLs */
    protected User requireUser(HttpServletRequest req) {
        User user = currentUser(req);
        if (user == null) {
            throw new AppException(401, "Please log in first.");
        }
        return user;
    }

    /** "/12/cancel" -> ["12", "cancel"]; no path -> [] */
    protected String[] pathParts(HttpServletRequest req) {
        String path = req.getPathInfo();
        if (path == null || path.equals("/")) {
            return new String[0];
        }
        return path.substring(1).split("/");
    }

    /** the number at position index of the path, e.g. /products/12 -> 12 */
    protected int pathId(HttpServletRequest req, int index) {
        String[] parts = pathParts(req);
        if (parts.length <= index) {
            throw AppException.notFound("Not found.");
        }
        try {
            return Integer.parseInt(parts[index]);
        } catch (NumberFormatException e) {
            throw AppException.notFound("Not found.");
        }
    }

    protected Integer intParam(HttpServletRequest req, String name) {
        String value = req.getParameter(name);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw AppException.badRequest("Invalid value for " + name + ".");
        }
    }
}

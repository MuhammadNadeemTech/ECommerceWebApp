package com.shop.filter;

import com.shop.model.User;
import com.shop.servlet.BaseServlet;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Runs BEFORE every request.
 *  1) adds security headers to every response
 *  2) API calls that change data must send the header "X-Requested-With: XMLHttpRequest"
 *     (other websites can not add this header with a simple form) -> protects against CSRF
 *  3) /api/cart and /api/orders need a logged-in user
 *  4) /api/admin needs an ADMIN
 */
@WebFilter("/*")
public class SecurityFilter extends HttpFilter {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {

        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("X-Frame-Options", "DENY");
        resp.setHeader("Referrer-Policy", "same-origin");

        String path = req.getRequestURI().substring(req.getContextPath().length());
        if (!path.startsWith("/api/")) {
            chain.doFilter(req, resp);   // normal page, image, CSS, JS
            return;
        }

        resp.setHeader("Cache-Control", "no-store");

        boolean changesData = !req.getMethod().equals("GET");
        if (changesData && !"XMLHttpRequest".equals(req.getHeader("X-Requested-With"))) {
            deny(resp, 403, "Request blocked.");
            return;
        }

        HttpSession session = req.getSession(false);
        User user = (session == null) ? null : (User) session.getAttribute(BaseServlet.SESSION_USER);

        if (path.startsWith("/api/admin/")) {
            if (user == null) {
                deny(resp, 401, "Please log in first.");
                return;
            }
            if (!user.isAdmin()) {
                deny(resp, 403, "Only admins can do this.");
                return;
            }
        } else if (path.startsWith("/api/cart") || path.startsWith("/api/orders")) {
            if (user == null) {
                deny(resp, 401, "Please log in first.");
                return;
            }
        }

        chain.doFilter(req, resp);
    }

    private void deny(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write("{\"error\":\"" + message + "\"}");
    }
}

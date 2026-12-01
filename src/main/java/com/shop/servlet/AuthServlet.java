package com.shop.servlet;

import com.shop.dao.UserDAO;
import com.shop.model.User;
import com.shop.util.AppException;
import com.shop.util.PasswordUtil;
import com.shop.util.Validator;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.Optional;

/**
 * POST /api/auth/register   create a customer account and log in
 * POST /api/auth/login      log in
 * POST /api/auth/logout     log out
 * GET  /api/auth/me         who is logged in (401 if nobody)
 */
@WebServlet("/api/auth/*")
public class AuthServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private final UserDAO userDAO = new UserDAO();

    record RegisterRequest(String fullName, String email, String phone, String password) {
    }

    record LoginRequest(String email, String password) {
    }

    @Override
    protected void handleGet(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        if (!"/me".equals(req.getPathInfo())) {
            throw AppException.notFound("Not found.");
        }
        User user = currentUser(req);
        if (user == null) {
            sendError(resp, 401, "Not logged in.");
        } else {
            sendOk(resp, user);
        }
    }

    @Override
    protected void handlePost(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String action = req.getPathInfo() == null ? "" : req.getPathInfo();
        switch (action) {
            case "/register" -> register(req, resp);
            case "/login" -> login(req, resp);
            case "/logout" -> logout(req, resp);
            default -> throw AppException.notFound("Not found.");
        }
    }

    private void register(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        RegisterRequest body = readJson(req, RegisterRequest.class);
        String name = Validator.personName(body.fullName(), "Full name");
        String email = Validator.email(body.email());
        String phone = Validator.phone(body.phone());
        String password = Validator.password(body.password());

        if (userDAO.emailExists(email)) {
            throw new AppException(409, "An account with this email already exists. Please log in.");
        }
        User user = userDAO.createCustomer(name, email, phone, PasswordUtil.hash(password));
        startSession(req, user);
        sendJson(resp, 201, user);
    }

    private void login(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        LoginRequest body = readJson(req, LoginRequest.class);
        String email = body.email() == null ? "" : body.email().trim().toLowerCase();

        Optional<UserDAO.Account> account = userDAO.findByEmail(email);
        // same message for "no such email" and "wrong password" (do not tell attackers which one)
        if (account.isEmpty() || !PasswordUtil.verify(body.password(), account.get().passwordHash())) {
            throw new AppException(401, "Wrong email or password.");
        }
        User user = account.get().user();
        startSession(req, user);
        sendOk(resp, user);
    }

    private void logout(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        sendMessage(resp, "Logged out.");
    }

    private void startSession(HttpServletRequest req, User user) {
        HttpSession session = req.getSession(true);
        req.changeSessionId();                 // new session id after login (stops session fixation)
        session.setAttribute(SESSION_USER, user);
        session.setMaxInactiveInterval(30 * 60);   // 30 minutes
    }
}

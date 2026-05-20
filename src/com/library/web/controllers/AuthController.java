package com.library.web.controllers;

import com.library.web.core.ApiException;
import com.library.web.core.HttpUtils;
import com.library.web.core.Json;
import com.library.web.data.MySqlDatabase;
import com.library.web.middleware.SessionManager;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

public class AuthController {
    private final MySqlDatabase db;
    private final SessionManager sessions;

    public AuthController(MySqlDatabase db, SessionManager sessions) {
        this.db = db;
        this.sessions = sessions;
    }

    public void login(HttpExchange exchange, String expectedRole) throws IOException {
        Map<String, String> form = HttpUtils.form(exchange);
        Map<String, Object> user = db.login(HttpUtils.required(form, "email").toLowerCase(),
                HttpUtils.required(form, "password"));
        String role = String.valueOf(user.get("role"));
        if (!expectedRole.equals(role)) throw new ApiException(403, "Use the correct login portal for your account.");
        int userId = asInt(user.get("user_id"));
        Integer adminId = user.get("admin_id") == null ? null : asInt(user.get("admin_id"));
        String studentId = user.get("student_id") == null ? null : String.valueOf(user.get("student_id"));
        String token = sessions.create(userId, String.valueOf(user.get("email")), role, studentId, adminId,
                String.valueOf(user.get("name")));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("user", user);
        HttpUtils.sendJson(exchange, 200, Json.ok(data));
    }

    public void register(HttpExchange exchange) throws IOException {
        Map<String, Object> student = db.registerStudent(HttpUtils.form(exchange));
        HttpUtils.sendJson(exchange, 201, Json.ok(Map.of("student", student)));
    }

    public void forgotPassword(HttpExchange exchange) throws IOException {
        String token = db.forgotPassword(HttpUtils.required(HttpUtils.form(exchange), "email").toLowerCase());
        HttpUtils.sendJson(exchange, 200, Json.ok(Map.of(
                "message", "Password reset token generated for demo use.",
                "resetToken", token
        )));
    }

    public void me(HttpExchange exchange) throws IOException {
        SessionManager.Session session = sessions.require(exchange);
        HttpUtils.sendJson(exchange, 200, Json.ok(Map.of(
                "userId", session.userId(),
                "email", session.email(),
                "role", session.role(),
                "studentId", session.studentId() == null ? "" : session.studentId(),
                "adminId", session.adminId() == null ? "" : session.adminId(),
                "name", session.name()
        )));
    }

    private int asInt(Object value) {
        if (value instanceof Number number) return number.intValue();
        return Integer.parseInt(String.valueOf(value));
    }
}

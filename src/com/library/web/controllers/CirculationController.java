package com.library.web.controllers;

import com.library.web.core.HttpUtils;
import com.library.web.core.Json;
import com.library.web.data.MySqlDatabase;
import com.library.web.middleware.SessionManager;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.Map;

public class CirculationController {
    private final MySqlDatabase db;
    private final SessionManager sessions;

    public CirculationController(MySqlDatabase db, SessionManager sessions) {
        this.db = db;
        this.sessions = sessions;
    }

    public void list(HttpExchange exchange) throws IOException {
        sessions.requireRole(exchange, "ADMIN");
        HttpUtils.sendJson(exchange, 200, Json.ok(Map.of("issuedBooks", db.issuedBooks(HttpUtils.query(exchange)))));
    }

    public void issue(HttpExchange exchange) throws IOException {
        SessionManager.Session session = sessions.requireRole(exchange, "ADMIN");
        HttpUtils.sendJson(exchange, 201, Json.ok(Map.of("issue", db.issueBook(HttpUtils.form(exchange),
                session.adminId() == null ? 1 : session.adminId(), session.userId()))));
    }

    public void returnBook(HttpExchange exchange, int issueId) throws IOException {
        SessionManager.Session session = sessions.requireRole(exchange, "ADMIN");
        HttpUtils.sendJson(exchange, 200, Json.ok(Map.of("issue", db.returnBook(issueId,
                session.adminId() == null ? 1 : session.adminId(), session.userId()))));
    }
}

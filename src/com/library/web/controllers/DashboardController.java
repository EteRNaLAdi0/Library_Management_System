package com.library.web.controllers;

import com.library.web.core.HttpUtils;
import com.library.web.core.Json;
import com.library.web.data.MySqlDatabase;
import com.library.web.middleware.SessionManager;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.Map;

public class DashboardController {
    private final MySqlDatabase db;
    private final SessionManager sessions;

    public DashboardController(MySqlDatabase db, SessionManager sessions) {
        this.db = db;
        this.sessions = sessions;
    }

    public void admin(HttpExchange exchange) throws IOException {
        sessions.requireRole(exchange, "ADMIN");
        HttpUtils.sendJson(exchange, 200, Json.ok(db.adminDashboard()));
    }

    public void student(HttpExchange exchange) throws IOException {
        SessionManager.Session session = sessions.requireRole(exchange, "STUDENT");
        HttpUtils.sendJson(exchange, 200, Json.ok(db.studentDashboard(session.studentId())));
    }
}

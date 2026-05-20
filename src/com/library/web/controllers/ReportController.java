package com.library.web.controllers;

import com.library.web.core.HttpUtils;
import com.library.web.core.Json;
import com.library.web.data.MySqlDatabase;
import com.library.web.middleware.SessionManager;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.Map;

public class ReportController {
    private final MySqlDatabase db;
    private final SessionManager sessions;

    public ReportController(MySqlDatabase db, SessionManager sessions) {
        this.db = db;
        this.sessions = sessions;
    }

    public void notifications(HttpExchange exchange) throws IOException {
        SessionManager.Session session = sessions.require(exchange);
        HttpUtils.sendJson(exchange, 200, Json.ok(Map.of("notifications", db.notifications(session.userId()))));
    }

    public void activityLogs(HttpExchange exchange) throws IOException {
        sessions.requireRole(exchange, "ADMIN");
        HttpUtils.sendJson(exchange, 200, Json.ok(Map.of("activityLogs", db.activityLogs())));
    }

    public void exportBooks(HttpExchange exchange) throws IOException {
        sessions.requireRole(exchange, "ADMIN");
        HttpUtils.send(exchange, 200, db.booksCsv(), "text/csv; charset=utf-8");
    }

    public void exportStudentsExcel(HttpExchange exchange) throws IOException {
        sessions.requireRole(exchange, "ADMIN");
        String body = db.studentsCsv();
        HttpUtils.send(exchange, 200, body, "application/vnd.ms-excel; charset=utf-8");
    }
}

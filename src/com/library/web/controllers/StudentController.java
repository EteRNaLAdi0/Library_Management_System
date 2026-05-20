package com.library.web.controllers;

import com.library.web.core.HttpUtils;
import com.library.web.core.Json;
import com.library.web.data.MySqlDatabase;
import com.library.web.middleware.SessionManager;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.Map;

public class StudentController {
    private final MySqlDatabase db;
    private final SessionManager sessions;

    public StudentController(MySqlDatabase db, SessionManager sessions) {
        this.db = db;
        this.sessions = sessions;
    }

    public void list(HttpExchange exchange) throws IOException {
        sessions.requireRole(exchange, "ADMIN");
        HttpUtils.sendJson(exchange, 200, Json.ok(Map.of("students", db.students(HttpUtils.query(exchange)))));
    }

    public void create(HttpExchange exchange) throws IOException {
        SessionManager.Session session = sessions.requireRole(exchange, "ADMIN");
        HttpUtils.sendJson(exchange, 201, Json.ok(Map.of("student", db.createStudent(HttpUtils.form(exchange), session.userId()))));
    }

    public void update(HttpExchange exchange, String studentId) throws IOException {
        SessionManager.Session session = sessions.requireRole(exchange, "ADMIN");
        HttpUtils.sendJson(exchange, 200, Json.ok(Map.of("student", db.updateStudent(studentId, HttpUtils.form(exchange), session.userId()))));
    }

    public void delete(HttpExchange exchange, String studentId) throws IOException {
        SessionManager.Session session = sessions.requireRole(exchange, "ADMIN");
        db.deleteStudent(studentId, session.userId());
        HttpUtils.sendJson(exchange, 200, Json.message("Student deleted."));
    }
}

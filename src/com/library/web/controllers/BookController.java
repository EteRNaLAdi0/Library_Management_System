package com.library.web.controllers;

import com.library.web.core.HttpUtils;
import com.library.web.core.Json;
import com.library.web.data.MySqlDatabase;
import com.library.web.middleware.SessionManager;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.Map;

public class BookController {
    private final MySqlDatabase db;
    private final SessionManager sessions;

    public BookController(MySqlDatabase db, SessionManager sessions) {
        this.db = db;
        this.sessions = sessions;
    }

    public void list(HttpExchange exchange) throws IOException {
        sessions.require(exchange);
        HttpUtils.sendJson(exchange, 200, Json.ok(Map.of("books", db.books(HttpUtils.query(exchange)))));
    }

    public void categories(HttpExchange exchange) throws IOException {
        sessions.require(exchange);
        HttpUtils.sendJson(exchange, 200, Json.ok(Map.of("categories", db.categories())));
    }

    public void create(HttpExchange exchange) throws IOException {
        SessionManager.Session session = sessions.requireRole(exchange, "ADMIN");
        HttpUtils.sendJson(exchange, 201, Json.ok(Map.of("book", db.createBook(HttpUtils.form(exchange), session.userId()))));
    }

    public void update(HttpExchange exchange, int bookId) throws IOException {
        SessionManager.Session session = sessions.requireRole(exchange, "ADMIN");
        HttpUtils.sendJson(exchange, 200, Json.ok(Map.of("book", db.updateBook(bookId, HttpUtils.form(exchange), session.userId()))));
    }

    public void delete(HttpExchange exchange, int bookId) throws IOException {
        SessionManager.Session session = sessions.requireRole(exchange, "ADMIN");
        db.deleteBook(bookId, session.userId());
        HttpUtils.sendJson(exchange, 200, Json.message("Book deleted."));
    }

    public void qr(HttpExchange exchange, int bookId) throws IOException {
        sessions.require(exchange);
        String svg = qrSvg("LIB-BOOK-" + bookId);
        HttpUtils.send(exchange, 200, svg, "image/svg+xml; charset=utf-8");
    }

    private String qrSvg(String value) {
        int size = 21;
        StringBuilder cells = new StringBuilder();
        int seed = Math.abs(value.hashCode());
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                boolean finder = (x < 7 && y < 7) || (x > 13 && y < 7) || (x < 7 && y > 13);
                boolean dark = finder || (((x * 31 + y * 17 + seed) % 5) < 2);
                if (dark) cells.append("<rect x='").append(x * 6).append("' y='").append(y * 6).append("' width='6' height='6'/>");
            }
        }
        return "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 126 126'><rect width='126' height='126' fill='white'/><g fill='black'>" + cells + "</g></svg>";
    }
}

package com.library.web.middleware;

import com.library.web.core.ApiException;
import com.sun.net.httpserver.HttpExchange;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SessionManager {
    private static final Map<String, Session> SESSIONS = new ConcurrentHashMap<>();
    private static final long SESSION_SECONDS = 60L * 60L * 8L;

    public String create(int userId, String email, String role, String studentId, Integer adminId, String name) {
        String token = UUID.randomUUID().toString().replace("-", "");
        SESSIONS.put(token, new Session(userId, email, role, studentId, adminId, name,
                Instant.now().plusSeconds(SESSION_SECONDS)));
        return token;
    }

    public Session require(HttpExchange exchange) {
        String auth = exchange.getRequestHeaders().getFirst("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) throw new ApiException(401, "Login required.");
        String token = auth.substring("Bearer ".length()).trim();
        Session session = SESSIONS.get(token);
        if (session == null || session.expiresAt().isBefore(Instant.now())) {
            SESSIONS.remove(token);
            throw new ApiException(401, "Session expired. Please login again.");
        }
        return session;
    }

    public Session requireRole(HttpExchange exchange, String role) {
        Session session = require(exchange);
        if (!role.equals(session.role())) throw new ApiException(403, "Access denied.");
        return session;
    }

    public record Session(int userId, String email, String role, String studentId, Integer adminId,
                          String name, Instant expiresAt) {
    }
}

package com.library.web;

import com.library.config.AppConfig;
import com.library.web.controllers.AuthController;
import com.library.web.controllers.BookController;
import com.library.web.controllers.CirculationController;
import com.library.web.controllers.DashboardController;
import com.library.web.controllers.ReportController;
import com.library.web.controllers.StudentController;
import com.library.web.core.ApiException;
import com.library.web.core.HttpUtils;
import com.library.web.core.Json;
import com.library.web.data.MySqlDatabase;
import com.library.web.middleware.SessionManager;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.concurrent.Executors;

public class LibraryWebServer {
    private final Path staticRoot;
    private final AuthController auth;
    private final DashboardController dashboard;
    private final BookController books;
    private final StudentController students;
    private final CirculationController circulation;
    private final ReportController reports;

    public static void main(String[] args) throws IOException {
        AppConfig config = AppConfig.load();
        new LibraryWebServer(config, Path.of("frontend")).start(config.port);
    }

    public LibraryWebServer(AppConfig config, Path staticRoot) {
        MySqlDatabase db = new MySqlDatabase(config);
        SessionManager sessions = new SessionManager();
        this.staticRoot = staticRoot.toAbsolutePath().normalize();
        this.auth = new AuthController(db, sessions);
        this.dashboard = new DashboardController(db, sessions);
        this.books = new BookController(db, sessions);
        this.students = new StudentController(db, sessions);
        this.circulation = new CirculationController(db, sessions);
        this.reports = new ReportController(db, sessions);
    }

    public void start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api", this::handleApi);
        server.createContext("/", exchange -> HttpUtils.sendFile(exchange, staticRoot));
        server.setExecutor(Executors.newFixedThreadPool(10));
        server.start();
        System.out.println("  Java backend running at http://localhost:" + port);
        System.out.println("  Frontend served from: " + staticRoot);
    }

    private void handleApi(HttpExchange exchange) throws IOException {
        try {
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                HttpUtils.sendJson(exchange, 204, "");
                return;
            }
            route(exchange);
        } catch (ApiException e) {
            HttpUtils.sendJson(exchange, e.status(), Json.error(e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            HttpUtils.sendJson(exchange, 500, Json.error("Server error: " + e.getMessage()));
        }
    }

    private void route(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();

        if (post(method) && path.equals("/api/auth/admin-login")) {
            auth.login(exchange, "ADMIN");
        } else if (post(method) && path.equals("/api/auth/student-login")) {
            auth.login(exchange, "STUDENT");
        } else if (post(method) && path.equals("/api/auth/register")) {
            auth.register(exchange);
        } else if (post(method) && path.equals("/api/auth/forgot-password")) {
            auth.forgotPassword(exchange);
        } else if (get(method) && path.equals("/api/auth/me")) {
            auth.me(exchange);
        } else if (get(method) && path.equals("/api/dashboard/admin")) {
            dashboard.admin(exchange);
        } else if (get(method) && path.equals("/api/dashboard/student")) {
            dashboard.student(exchange);
        } else if (get(method) && path.equals("/api/categories")) {
            books.categories(exchange);
        } else if (get(method) && path.equals("/api/books")) {
            books.list(exchange);
        } else if (post(method) && path.equals("/api/books")) {
            books.create(exchange);
        } else if (put(method) && HttpUtils.pathId(path, "/api/books/") != null) {
            books.update(exchange, HttpUtils.pathId(path, "/api/books/"));
        } else if (delete(method) && HttpUtils.pathId(path, "/api/books/") != null) {
            books.delete(exchange, HttpUtils.pathId(path, "/api/books/"));
        } else if (get(method) && qrBookId(path) != null) {
            books.qr(exchange, qrBookId(path));
        } else if (get(method) && path.equals("/api/students")) {
            students.list(exchange);
        } else if (post(method) && path.equals("/api/students")) {
            students.create(exchange);
        } else if (put(method) && path.startsWith("/api/students/")) {
            students.update(exchange, path.substring("/api/students/".length()));
        } else if (delete(method) && path.startsWith("/api/students/")) {
            students.delete(exchange, path.substring("/api/students/".length()));
        } else if (get(method) && path.equals("/api/issued-books")) {
            circulation.list(exchange);
        } else if (post(method) && path.equals("/api/issued-books")) {
            circulation.issue(exchange);
        } else if (post(method) && returnIssueId(path) != null) {
            circulation.returnBook(exchange, returnIssueId(path));
        } else if (get(method) && path.equals("/api/notifications")) {
            reports.notifications(exchange);
        } else if (get(method) && path.equals("/api/activity-logs")) {
            reports.activityLogs(exchange);
        } else if (get(method) && path.equals("/api/reports/books.csv")) {
            reports.exportBooks(exchange);
        } else if (get(method) && path.equals("/api/reports/students.xls")) {
            reports.exportStudentsExcel(exchange);
        } else {
            throw new ApiException(404, "Endpoint not found.");
        }
    }

    private Integer returnIssueId(String path) {
        String prefix = "/api/issued-books/";
        String suffix = "/return";
        if (!path.startsWith(prefix) || !path.endsWith(suffix)) return null;
        try {
            return Integer.parseInt(path.substring(prefix.length(), path.length() - suffix.length()));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer qrBookId(String path) {
        String prefix = "/api/books/";
        String suffix = "/qr";
        if (!path.startsWith(prefix) || !path.endsWith(suffix)) return null;
        try {
            return Integer.parseInt(path.substring(prefix.length(), path.length() - suffix.length()));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean get(String method) { return "GET".equalsIgnoreCase(method); }
    private boolean post(String method) { return "POST".equalsIgnoreCase(method); }
    private boolean put(String method) { return "PUT".equalsIgnoreCase(method); }
    private boolean delete(String method) { return "DELETE".equalsIgnoreCase(method); }
}

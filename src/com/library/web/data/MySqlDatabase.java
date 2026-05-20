package com.library.web.data;

import com.library.config.AppConfig;
import com.library.web.core.ApiException;
import com.library.web.security.PasswordUtil;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MySqlDatabase {
    private static final int LOAN_DAYS = 14;
    private static final int FINE_PER_DAY = 5;

    private final AppConfig config;

    public MySqlDatabase(AppConfig config) {
        this.config = config;
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("MySQL JDBC driver not found. Run with Maven so mysql-connector-j is available.");
        }
    }

    public Map<String, Object> login(String email, String password) {
        String sql = """
                SELECT u.user_id, u.email, u.password_hash, u.role, u.status,
                       s.student_id, a.admin_id, COALESCE(a.name, s.name) AS name
                FROM users u
                LEFT JOIN students s ON s.user_id = u.user_id
                LEFT JOIN admins a ON a.user_id = u.user_id
                WHERE u.email = ?""";
        try (Connection conn = connection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ResultSet rs = ps.executeQuery();
            if (!rs.next() || !"ACTIVE".equals(rs.getString("status"))
                    || !PasswordUtil.verify(password, rs.getString("password_hash"))) {
                throw new ApiException(401, "Invalid email or password.");
            }
            int userId = rs.getInt("user_id");
            execute(conn, "UPDATE users SET last_login = NOW() WHERE user_id = ?", userId);
            log(conn, userId, "LOGIN", "users", String.valueOf(userId), "User signed in");
            return row(rs);
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public Map<String, Object> registerStudent(Map<String, String> form) {
        String studentId = required(form, "studentId").toUpperCase();
        String name = required(form, "name");
        String email = required(form, "email").toLowerCase();
        String password = required(form, "password");
        String phone = text(form, "phone");
        String course = required(form, "course");
        int semester = intValue(form, "semester", 1);

        try (Connection conn = connection()) {
            conn.setAutoCommit(false);
            try {
                int userId;
                try (PreparedStatement ps = conn.prepareStatement("""
                        INSERT INTO users(email, password_hash, role, status)
                        VALUES(?, ?, 'STUDENT', 'ACTIVE')""", Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, email);
                    ps.setString(2, PasswordUtil.hash(password));
                    ps.executeUpdate();
                    userId = generatedId(ps);
                }
                try (PreparedStatement ps = conn.prepareStatement("""
                        INSERT INTO students(student_id, user_id, name, email, phone, course, semester, status)
                        VALUES(?, ?, ?, ?, ?, ?, ?, 'ACTIVE')""")) {
                    ps.setString(1, studentId);
                    ps.setInt(2, userId);
                    ps.setString(3, name);
                    ps.setString(4, email);
                    ps.setString(5, phone);
                    ps.setString(6, course);
                    ps.setInt(7, semester);
                    ps.executeUpdate();
                }
                log(conn, userId, "REGISTER", "students", studentId, "Student registered");
                conn.commit();
                return studentById(studentId);
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public String forgotPassword(String email) {
        String token = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        try (Connection conn = connection(); PreparedStatement ps = conn.prepareStatement("""
                UPDATE users
                SET reset_token = ?, reset_token_expires = DATE_ADD(NOW(), INTERVAL 30 MINUTE)
                WHERE email = ?""")) {
            ps.setString(1, token);
            ps.setString(2, email);
            if (ps.executeUpdate() == 0) throw new ApiException(404, "No account found for this email.");
            return token;
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public Map<String, Object> adminDashboard() {
        try (Connection conn = connection()) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("totalBooks", scalar(conn, "SELECT COUNT(*) FROM books"));
            data.put("bookCopies", scalar(conn, "SELECT COALESCE(SUM(quantity), 0) FROM books"));
            data.put("issuedBooks", scalar(conn, "SELECT COUNT(*) FROM issued_books WHERE status IN ('ISSUED','OVERDUE')"));
            data.put("returnedBooks", scalar(conn, "SELECT COUNT(*) FROM issued_books WHERE status='RETURNED'"));
            data.put("overdueBooks", scalar(conn, "SELECT COUNT(*) FROM issued_books WHERE status='OVERDUE' OR (status='ISSUED' AND due_date < CURDATE())"));
            data.put("totalStudents", scalar(conn, "SELECT COUNT(*) FROM students"));
            data.put("pendingFine", scalar(conn, "SELECT COALESCE(SUM(amount), 0) FROM fines WHERE status='PENDING'"));
            data.put("notifications", query(conn, "SELECT * FROM notifications ORDER BY created_at DESC LIMIT 5"));
            data.put("activityLogs", query(conn, "SELECT * FROM activity_logs ORDER BY created_at DESC LIMIT 8"));
            return data;
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public Map<String, Object> studentDashboard(String studentId) {
        try (Connection conn = connection()) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("borrowedBooks", query(conn, """
                    SELECT ib.issue_id, ib.book_id, b.title, b.author, c.name AS category,
                           ib.issue_date, ib.due_date, ib.status,
                           CASE WHEN ib.due_date < CURDATE() AND ib.status <> 'RETURNED'
                                THEN DATEDIFF(CURDATE(), ib.due_date) * ? ELSE 0 END AS fine
                    FROM issued_books ib
                    JOIN books b ON b.book_id = ib.book_id
                    JOIN categories c ON c.category_id = b.category_id
                    WHERE ib.student_id = ? AND ib.status IN ('ISSUED','OVERDUE')
                    ORDER BY ib.due_date""", FINE_PER_DAY, studentId));
            data.put("fineStatus", query(conn, """
                    SELECT f.fine_id, f.issue_id, b.title, f.amount, f.status, f.calculated_on
                    FROM fines f
                    JOIN issued_books ib ON ib.issue_id = f.issue_id
                    JOIN books b ON b.book_id = ib.book_id
                    WHERE f.student_id = ?
                    ORDER BY f.calculated_on DESC""", studentId));
            data.put("availableBooks", query(conn, """
                    SELECT b.book_id, b.title, b.author, c.name AS category, b.available_quantity, b.shelf_number
                    FROM books b
                    JOIN categories c ON c.category_id = b.category_id
                    WHERE b.available_quantity > 0
                    ORDER BY b.title
                    LIMIT 12"""));
            return data;
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public List<Map<String, Object>> categories() {
        try (Connection conn = connection()) {
            return query(conn, "SELECT category_id, name, description FROM categories ORDER BY name");
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public List<Map<String, Object>> books(Map<String, String> filters) {
        StringBuilder sql = new StringBuilder("""
                SELECT b.book_id, b.title, b.author, c.name AS category, b.category_id,
                       b.isbn, b.quantity, b.available_quantity, b.shelf_number,
                       b.published_year, b.qr_code_value,
                       CASE WHEN b.available_quantity > 0 THEN 'Available' ELSE 'Unavailable' END AS availability_status
                FROM books b
                JOIN categories c ON c.category_id = b.category_id
                WHERE 1=1""");
        List<Object> params = new ArrayList<>();
        String search = text(filters, "search");
        if (!search.isBlank()) {
            sql.append(" AND (LOWER(b.title) LIKE ? OR LOWER(b.author) LIKE ? OR LOWER(b.isbn) LIKE ?)");
            String keyword = "%" + search.toLowerCase() + "%";
            params.add(keyword);
            params.add(keyword);
            params.add(keyword);
        }
        String category = text(filters, "category");
        if (!category.isBlank()) {
            sql.append(" AND c.name = ?");
            params.add(category);
        }
        String author = text(filters, "author");
        if (!author.isBlank()) {
            sql.append(" AND LOWER(b.author) LIKE ?");
            params.add("%" + author.toLowerCase() + "%");
        }
        sql.append(" ORDER BY b.title LIMIT ? OFFSET ?");
        int page = Math.max(1, intValue(filters, "page", 1));
        int limit = Math.min(50, Math.max(5, intValue(filters, "limit", 10)));
        params.add(limit);
        params.add((page - 1) * limit);
        try (Connection conn = connection()) {
            return query(conn, sql.toString(), params.toArray());
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public Map<String, Object> createBook(Map<String, String> form, int userId) {
        try (Connection conn = connection()) {
            int categoryId = categoryId(conn, required(form, "category"));
            try (PreparedStatement ps = conn.prepareStatement("""
                    INSERT INTO books(title, author, category_id, isbn, quantity, available_quantity,
                                      shelf_number, published_year, qr_code_value)
                    VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?)""", Statement.RETURN_GENERATED_KEYS)) {
                int quantity = intValue(form, "quantity", 1);
                ps.setString(1, required(form, "title"));
                ps.setString(2, required(form, "author"));
                ps.setInt(3, categoryId);
                ps.setString(4, required(form, "isbn"));
                ps.setInt(5, quantity);
                ps.setInt(6, quantity);
                ps.setString(7, required(form, "shelfNumber"));
                ps.setInt(8, intValue(form, "publishedYear", 0));
                ps.setString(9, "LIB-BOOK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
                ps.executeUpdate();
                int id = generatedId(ps);
                log(conn, userId, "CREATE_BOOK", "books", String.valueOf(id), "Book added");
                return bookById(id);
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public Map<String, Object> updateBook(int bookId, Map<String, String> form, int userId) {
        try (Connection conn = connection()) {
            int activeIssues = intScalar(conn,
                    "SELECT COUNT(*) FROM issued_books WHERE book_id=? AND status IN ('ISSUED','OVERDUE')", bookId);
            int quantity = intValue(form, "quantity", 1);
            if (quantity < activeIssues) throw new ApiException(409, "Quantity cannot be less than active issued copies.");
            int categoryId = categoryId(conn, required(form, "category"));
            try (PreparedStatement ps = conn.prepareStatement("""
                    UPDATE books
                    SET title=?, author=?, category_id=?, isbn=?, quantity=?,
                        available_quantity=?, shelf_number=?, published_year=?
                    WHERE book_id=?""")) {
                ps.setString(1, required(form, "title"));
                ps.setString(2, required(form, "author"));
                ps.setInt(3, categoryId);
                ps.setString(4, required(form, "isbn"));
                ps.setInt(5, quantity);
                ps.setInt(6, quantity - activeIssues);
                ps.setString(7, required(form, "shelfNumber"));
                ps.setInt(8, intValue(form, "publishedYear", 0));
                ps.setInt(9, bookId);
                if (ps.executeUpdate() == 0) throw new ApiException(404, "Book not found.");
            }
            log(conn, userId, "UPDATE_BOOK", "books", String.valueOf(bookId), "Book updated");
            return bookById(bookId);
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public void deleteBook(int bookId, int userId) {
        try (Connection conn = connection()) {
            int active = intScalar(conn,
                    "SELECT COUNT(*) FROM issued_books WHERE book_id=? AND status IN ('ISSUED','OVERDUE')", bookId);
            if (active > 0) throw new ApiException(409, "Cannot delete a book with active issues.");
            int history = intScalar(conn, "SELECT COUNT(*) FROM issued_books WHERE book_id=?", bookId);
            if (history > 0) throw new ApiException(409, "Book has transaction history. Keep it for audit records.");
            execute(conn, "DELETE FROM books WHERE book_id=?", bookId);
            log(conn, userId, "DELETE_BOOK", "books", String.valueOf(bookId), "Book deleted");
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public List<Map<String, Object>> students(Map<String, String> filters) {
        StringBuilder sql = new StringBuilder("SELECT * FROM students WHERE 1=1");
        List<Object> params = new ArrayList<>();
        String search = text(filters, "search");
        if (!search.isBlank()) {
            sql.append(" AND (LOWER(name) LIKE ? OR LOWER(student_id) LIKE ? OR LOWER(email) LIKE ? OR LOWER(course) LIKE ?)");
            String keyword = "%" + search.toLowerCase() + "%";
            params.add(keyword);
            params.add(keyword);
            params.add(keyword);
            params.add(keyword);
        }
        sql.append(" ORDER BY name LIMIT ? OFFSET ?");
        int page = Math.max(1, intValue(filters, "page", 1));
        int limit = Math.min(50, Math.max(5, intValue(filters, "limit", 10)));
        params.add(limit);
        params.add((page - 1) * limit);
        try (Connection conn = connection()) {
            return query(conn, sql.toString(), params.toArray());
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public Map<String, Object> createStudent(Map<String, String> form, int userId) {
        Map<String, Object> student = registerStudent(form);
        try (Connection conn = connection()) {
            log(conn, userId, "CREATE_STUDENT", "students", String.valueOf(student.get("student_id")), "Student added by admin");
        } catch (SQLException e) {
            throw dbError(e);
        }
        return student;
    }

    public Map<String, Object> updateStudent(String studentId, Map<String, String> form, int userId) {
        try (Connection conn = connection(); PreparedStatement ps = conn.prepareStatement("""
                UPDATE students
                SET name=?, email=?, phone=?, course=?, semester=?, status=?
                WHERE student_id=?""")) {
            ps.setString(1, required(form, "name"));
            ps.setString(2, required(form, "email").toLowerCase());
            ps.setString(3, text(form, "phone"));
            ps.setString(4, required(form, "course"));
            ps.setInt(5, intValue(form, "semester", 1));
            ps.setString(6, text(form, "status").isBlank() ? "ACTIVE" : text(form, "status"));
            ps.setString(7, studentId);
            if (ps.executeUpdate() == 0) throw new ApiException(404, "Student not found.");
            log(conn, userId, "UPDATE_STUDENT", "students", studentId, "Student updated");
            return studentById(studentId);
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public void deleteStudent(String studentId, int userId) {
        try (Connection conn = connection()) {
            int active = intScalar(conn,
                    "SELECT COUNT(*) FROM issued_books WHERE student_id=? AND status IN ('ISSUED','OVERDUE')", studentId);
            if (active > 0) throw new ApiException(409, "Cannot delete a student with active issued books.");
            int history = intScalar(conn, "SELECT COUNT(*) FROM issued_books WHERE student_id=?", studentId);
            if (history > 0) throw new ApiException(409, "Student has transaction history. Keep it for audit records.");
            execute(conn, "DELETE FROM students WHERE student_id=?", studentId);
            log(conn, userId, "DELETE_STUDENT", "students", studentId, "Student deleted");
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public List<Map<String, Object>> issuedBooks(Map<String, String> filters) {
        String status = text(filters, "status");
        String sql = """
                SELECT ib.issue_id, ib.book_id, b.title, ib.student_id, s.name AS student_name,
                       ib.issue_date, ib.due_date, ib.return_date, ib.status, ib.renew_count,
                       CASE WHEN ib.status <> 'RETURNED' AND ib.due_date < CURDATE()
                            THEN DATEDIFF(CURDATE(), ib.due_date) * ? ELSE 0 END AS fine
                FROM issued_books ib
                JOIN books b ON b.book_id = ib.book_id
                JOIN students s ON s.student_id = ib.student_id
                WHERE (? = '' OR ib.status = ?)
                ORDER BY ib.due_date DESC""";
        try (Connection conn = connection()) {
            return query(conn, sql, FINE_PER_DAY, status, status);
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public Map<String, Object> issueBook(Map<String, String> form, int adminId, int userId) {
        int bookId = intValue(form, "bookId", 0);
        String studentId = required(form, "studentId").toUpperCase();
        LocalDate issueDate = LocalDate.now();
        LocalDate dueDate = issueDate.plusDays(LOAN_DAYS);
        try (Connection conn = connection()) {
            conn.setAutoCommit(false);
            try {
                Map<String, Object> book = single(conn, "SELECT * FROM books WHERE book_id=? FOR UPDATE", bookId);
                if (book == null) throw new ApiException(404, "Book not found.");
                Map<String, Object> student = single(conn, "SELECT * FROM students WHERE student_id=?", studentId);
                if (student == null) throw new ApiException(404, "Student not found.");
                if (!"ACTIVE".equals(student.get("status"))) throw new ApiException(409, "Student is inactive.");
                int available = ((Number) book.get("available_quantity")).intValue();
                if (available <= 0) throw new ApiException(409, "Book is not available.");
                int duplicate = intScalar(conn, """
                        SELECT COUNT(*) FROM issued_books
                        WHERE book_id=? AND student_id=? AND status IN ('ISSUED','OVERDUE')""", bookId, studentId);
                if (duplicate > 0) throw new ApiException(409, "Student already has this book issued.");
                int activeCount = intScalar(conn,
                        "SELECT COUNT(*) FROM issued_books WHERE student_id=? AND status IN ('ISSUED','OVERDUE')", studentId);
                if (activeCount >= 3) throw new ApiException(409, "Student issue limit reached.");
                int issueId;
                try (PreparedStatement ps = conn.prepareStatement("""
                        INSERT INTO issued_books(book_id, student_id, issue_date, due_date, status, issued_by)
                        VALUES(?, ?, ?, ?, 'ISSUED', ?)""", Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, bookId);
                    ps.setString(2, studentId);
                    ps.setDate(3, Date.valueOf(issueDate));
                    ps.setDate(4, Date.valueOf(dueDate));
                    ps.setInt(5, adminId);
                    ps.executeUpdate();
                    issueId = generatedId(ps);
                }
                execute(conn, "UPDATE books SET available_quantity = available_quantity - 1 WHERE book_id=?", bookId);
                log(conn, userId, "ISSUE_BOOK", "issued_books", String.valueOf(issueId), "Issued book " + bookId + " to " + studentId);
                notifyStudent(conn, studentId, "Book issued", "Your book is due on " + dueDate, "INFO");
                conn.commit();
                return issueById(issueId);
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public Map<String, Object> returnBook(int issueId, int adminId, int userId) {
        try (Connection conn = connection()) {
            conn.setAutoCommit(false);
            try {
                Map<String, Object> issue = single(conn, "SELECT * FROM issued_books WHERE issue_id=? FOR UPDATE", issueId);
                if (issue == null) throw new ApiException(404, "Issue record not found.");
                if ("RETURNED".equals(issue.get("status"))) throw new ApiException(409, "Book already returned.");
                LocalDate dueDate = LocalDate.parse(String.valueOf(issue.get("due_date")));
                LocalDate today = LocalDate.now();
                long overdueDays = Math.max(0, java.time.temporal.ChronoUnit.DAYS.between(dueDate, today));
                double fine = overdueDays * FINE_PER_DAY;
                execute(conn, """
                        UPDATE issued_books
                        SET status='RETURNED', return_date=CURDATE(), returned_to=?
                        WHERE issue_id=?""", adminId, issueId);
                execute(conn, "UPDATE books SET available_quantity = available_quantity + 1 WHERE book_id=?",
                        ((Number) issue.get("book_id")).intValue());
                if (fine > 0) {
                    execute(conn, """
                            INSERT INTO fines(issue_id, student_id, amount, status, calculated_on)
                            VALUES(?, ?, ?, 'PENDING', CURDATE())
                            ON DUPLICATE KEY UPDATE amount=VALUES(amount), status='PENDING', calculated_on=CURDATE()""",
                            issueId, issue.get("student_id"), fine);
                }
                log(conn, userId, "RETURN_BOOK", "issued_books", String.valueOf(issueId), "Returned book");
                notifyStudent(conn, String.valueOf(issue.get("student_id")), "Book returned",
                        fine > 0 ? "Return recorded. Fine pending: Rs. " + fine : "Return recorded with no fine.", fine > 0 ? "FINE" : "INFO");
                conn.commit();
                return issueById(issueId);
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public List<Map<String, Object>> notifications(Integer userId) {
        try (Connection conn = connection()) {
            if (userId == null) return query(conn, "SELECT * FROM notifications ORDER BY created_at DESC LIMIT 20");
            return query(conn, "SELECT * FROM notifications WHERE user_id=? ORDER BY created_at DESC LIMIT 20", userId);
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public List<Map<String, Object>> activityLogs() {
        try (Connection conn = connection()) {
            return query(conn, "SELECT * FROM activity_logs ORDER BY created_at DESC LIMIT 50");
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public String booksCsv() {
        return csv(books(Map.of("limit", "50")));
    }

    public String studentsCsv() {
        return csv(students(Map.of("limit", "50")));
    }

    private Map<String, Object> bookById(int bookId) throws SQLException {
        try (Connection conn = connection()) {
            return single(conn, """
                    SELECT b.book_id, b.title, b.author, c.name AS category, b.category_id, b.isbn,
                           b.quantity, b.available_quantity, b.shelf_number, b.published_year, b.qr_code_value
                    FROM books b JOIN categories c ON c.category_id = b.category_id
                    WHERE b.book_id=?""", bookId);
        }
    }

    private Map<String, Object> studentById(String studentId) throws SQLException {
        try (Connection conn = connection()) {
            return single(conn, "SELECT * FROM students WHERE student_id=?", studentId);
        }
    }

    private Map<String, Object> issueById(int issueId) throws SQLException {
        try (Connection conn = connection()) {
            return single(conn, """
                    SELECT ib.issue_id, ib.book_id, b.title, ib.student_id, s.name AS student_name,
                           ib.issue_date, ib.due_date, ib.return_date, ib.status, ib.renew_count
                    FROM issued_books ib
                    JOIN books b ON b.book_id = ib.book_id
                    JOIN students s ON s.student_id = ib.student_id
                    WHERE ib.issue_id=?""", issueId);
        }
    }

    private int categoryId(Connection conn, String name) throws SQLException {
        Map<String, Object> category = single(conn, "SELECT category_id FROM categories WHERE name=?", name);
        if (category != null) return ((Number) category.get("category_id")).intValue();
        try (PreparedStatement ps = conn.prepareStatement("INSERT INTO categories(name) VALUES(?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.executeUpdate();
            return generatedId(ps);
        }
    }

    private void notifyStudent(Connection conn, String studentId, String title, String message, String type) throws SQLException {
        Map<String, Object> user = single(conn, "SELECT user_id FROM students WHERE student_id=?", studentId);
        if (user == null || user.get("user_id") == null) return;
        execute(conn, "INSERT INTO notifications(user_id, title, message, type) VALUES(?, ?, ?, ?)",
                user.get("user_id"), title, message, type);
    }

    private void log(Connection conn, int userId, String action, String entityType, String entityId, String details) throws SQLException {
        execute(conn, """
                INSERT INTO activity_logs(user_id, action, entity_type, entity_id, details, ip_address)
                VALUES(?, ?, ?, ?, ?, '127.0.0.1')""", userId, action, entityType, entityId, details);
    }

    private Connection connection() throws SQLException {
        return DriverManager.getConnection(config.dbUrl, config.dbUser, config.dbPassword);
    }

    private List<Map<String, Object>> query(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            ResultSet rs = ps.executeQuery();
            List<Map<String, Object>> rows = new ArrayList<>();
            while (rs.next()) rows.add(row(rs));
            return rows;
        }
    }

    private Map<String, Object> single(Connection conn, String sql, Object... params) throws SQLException {
        List<Map<String, Object>> rows = query(conn, sql, params);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private int scalar(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private int intScalar(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private void execute(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            ps.executeUpdate();
        }
    }

    private void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
    }

    private int generatedId(PreparedStatement ps) throws SQLException {
        ResultSet rs = ps.getGeneratedKeys();
        if (!rs.next()) throw new SQLException("No generated key returned.");
        return rs.getInt(1);
    }

    private Map<String, Object> row(ResultSet rs) throws SQLException {
        ResultSetMetaData meta = rs.getMetaData();
        Map<String, Object> row = new LinkedHashMap<>();
        for (int i = 1; i <= meta.getColumnCount(); i++) {
            Object value = rs.getObject(i);
            if (value instanceof java.sql.Date || value instanceof java.sql.Timestamp) {
                row.put(meta.getColumnLabel(i), String.valueOf(value));
            } else {
                row.put(meta.getColumnLabel(i), value);
            }
        }
        return row;
    }

    private String csv(List<Map<String, Object>> rows) {
        if (rows.isEmpty()) return "";
        StringBuilder csv = new StringBuilder();
        csv.append(String.join(",", rows.get(0).keySet())).append("\n");
        for (Map<String, Object> row : rows) {
            boolean first = true;
            for (Object value : row.values()) {
                if (!first) csv.append(",");
                csv.append("\"").append(String.valueOf(value == null ? "" : value).replace("\"", "\"\"")).append("\"");
                first = false;
            }
            csv.append("\n");
        }
        return csv.toString();
    }

    private String text(Map<String, String> form, String key) {
        return form.getOrDefault(key, "").trim();
    }

    private String required(Map<String, String> form, String key) {
        String value = text(form, key);
        if (value.isBlank()) throw new ApiException(400, key + " is required.");
        return value;
    }

    private int intValue(Map<String, String> form, String key, int fallback) {
        String value = text(form, key);
        if (value.isBlank()) return fallback;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new ApiException(400, key + " must be a number.");
        }
    }

    private RuntimeException dbError(SQLException e) {
        if (e.getMessage() != null && e.getMessage().contains("Duplicate")) {
            return new ApiException(409, "Duplicate value violates a unique database constraint.");
        }
        return new ApiException(500, "Database error: " + e.getMessage());
    }
}

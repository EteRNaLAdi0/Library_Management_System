package com.library.storage;

import com.library.models.Book;
import com.library.models.Student;
import com.library.models.Transaction;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class DatabaseManager {

    private Connection conn;
    private static final String DB_URL = "jdbc:sqlite:library.db";

    public DatabaseManager() {
        try {
            Class.forName("org.sqlite.JDBC");
            conn = DriverManager.getConnection(DB_URL);
            conn.createStatement().execute("PRAGMA foreign_keys = ON");
            createTables();
            migrateTables();
            System.out.println("  Database connected: library.db");
        } catch (ClassNotFoundException e) {
            System.out.println("ERROR: SQLite JDBC driver not found. Add sqlite-jdbc JAR to classpath.");
            System.exit(1);
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            System.exit(1);
        }
    }

    private void createTables() throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute("""
                    CREATE TABLE IF NOT EXISTS books (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    title TEXT NOT NULL,
                    author TEXT NOT NULL,
                    isbn TEXT UNIQUE,
                    category TEXT DEFAULT 'General',
                    publisher TEXT DEFAULT '',
                    publication_year INTEGER DEFAULT 0 CHECK(publication_year >= 0),
                    rack_location TEXT DEFAULT '',
                    total_copies INTEGER DEFAULT 1 CHECK(total_copies >= 1),
                    available_copies INTEGER DEFAULT 1 CHECK(available_copies >= 0 AND available_copies <= total_copies)
                    )""");

            st.execute("""
                    CREATE TABLE IF NOT EXISTS students (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL,
                        student_id TEXT UNIQUE NOT NULL,
                        email TEXT,
                        phone TEXT DEFAULT '',
                        department TEXT DEFAULT 'General',
                        active INTEGER DEFAULT 1 CHECK(active IN (0, 1))
                    )""");

            st.execute("""
                    CREATE TABLE IF NOT EXISTS transactions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        book_id INTEGER NOT NULL REFERENCES books(id),
                        student_id INTEGER NOT NULL REFERENCES students(id),
                        issue_date TEXT NOT NULL,
                        due_date TEXT,
                        return_date TEXT,
                        status TEXT DEFAULT 'ISSUED' CHECK(status IN ('ISSUED', 'RETURNED')),
                        renewals INTEGER DEFAULT 0 CHECK(renewals >= 0)
                    )""");

            st.execute("CREATE INDEX IF NOT EXISTS idx_books_title ON books(title)");
            st.execute("CREATE INDEX IF NOT EXISTS idx_students_student_id ON students(student_id)");
            st.execute("CREATE INDEX IF NOT EXISTS idx_transactions_due_date ON transactions(due_date)");
            st.execute("""
                    CREATE UNIQUE INDEX IF NOT EXISTS idx_unique_active_issue
                    ON transactions(book_id, student_id)
                    WHERE status='ISSUED'""");
        }
    }

    private void migrateTables() throws SQLException {
        addColumnIfMissing("books", "category", "TEXT DEFAULT 'General'");
        addColumnIfMissing("books", "publisher", "TEXT DEFAULT ''");
        addColumnIfMissing("books", "publication_year", "INTEGER DEFAULT 0");
        addColumnIfMissing("books", "rack_location", "TEXT DEFAULT ''");
        addColumnIfMissing("students", "phone", "TEXT DEFAULT ''");
        addColumnIfMissing("students", "department", "TEXT DEFAULT 'General'");
        addColumnIfMissing("students", "active", "INTEGER DEFAULT 1");
        addColumnIfMissing("transactions", "due_date", "TEXT");
        addColumnIfMissing("transactions", "renewals", "INTEGER DEFAULT 0");
        try (Statement st = conn.createStatement()) {
            st.executeUpdate("UPDATE transactions SET due_date = date(issue_date, '+14 day') WHERE due_date IS NULL");
        }
    }

    private void addColumnIfMissing(String table, String column, String definition) throws SQLException {
        try (ResultSet rs = conn.createStatement().executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) {
                if (column.equalsIgnoreCase(rs.getString("name"))) return;
            }
        }
        try (Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
        }
    }

    public boolean insertBook(Book book) {
        String sql = """
                INSERT INTO books(title, author, isbn, category, publisher, publication_year, rack_location,
                                  total_copies, available_copies)
                VALUES(?,?,?,?,?,?,?,?,?)""";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindBookFields(ps, book);
            ps.setInt(8, book.getTotalCopies());
            ps.setInt(9, book.getAvailableCopies());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) book.setId(keys.getInt(1));
            return true;
        } catch (SQLException e) {
            printSqlError(e, "A book with that ISBN already exists.");
            return false;
        }
    }

    public boolean updateBook(Book book) {
        String sql = """
                UPDATE books
                SET title=?, author=?, isbn=?, category=?, publisher=?, publication_year=?, rack_location=?,
                    total_copies=?, available_copies=?
                WHERE id=?""";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bindBookFields(ps, book);
            ps.setInt(8, book.getTotalCopies());
            ps.setInt(9, book.getAvailableCopies());
            ps.setInt(10, book.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            printSqlError(e, "A book with that ISBN already exists.");
            return false;
        }
    }

    public boolean updateBookAvailability(Book book) {
        String sql = "UPDATE books SET available_copies=? WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, book.getAvailableCopies());
            ps.setInt(2, book.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("  DB error: " + e.getMessage());
            return false;
        }
    }

    public boolean deleteBook(int id) {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM books WHERE id=?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("  DB error: " + e.getMessage());
            return false;
        }
    }

    public Book getBookById(int id) {
        String sql = "SELECT * FROM books WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapBook(rs);
        } catch (SQLException e) {
            System.out.println("  DB error: " + e.getMessage());
        }
        return null;
    }

    public List<Book> getAllBooks() {
        List<Book> list = new ArrayList<>();
        try (ResultSet rs = conn.createStatement().executeQuery("SELECT * FROM books ORDER BY title")) {
            while (rs.next()) list.add(mapBook(rs));
        } catch (SQLException e) {
            System.out.println("  DB error: " + e.getMessage());
        }
        return list;
    }

    public List<Book> searchBooks(String keyword) {
        List<Book> list = new ArrayList<>();
        String sql = """
                SELECT * FROM books
                WHERE LOWER(title) LIKE ? OR LOWER(author) LIKE ? OR LOWER(isbn) LIKE ?
                   OR LOWER(category) LIKE ? OR LOWER(rack_location) LIKE ?
                ORDER BY title""";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            String kw = "%" + keyword.toLowerCase() + "%";
            for (int i = 1; i <= 5; i++) ps.setString(i, kw);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapBook(rs));
        } catch (SQLException e) {
            System.out.println("  DB error: " + e.getMessage());
        }
        return list;
    }

    public List<Book> getPopularBooks() {
        List<Book> list = new ArrayList<>();
        String sql = """
                SELECT b.*, COUNT(t.id) AS borrow_count
                FROM books b
                LEFT JOIN transactions t ON t.book_id = b.id
                GROUP BY b.id
                ORDER BY borrow_count DESC, b.title
                LIMIT 10""";
        try (ResultSet rs = conn.createStatement().executeQuery(sql)) {
            while (rs.next()) list.add(mapBook(rs));
        } catch (SQLException e) {
            System.out.println("  DB error: " + e.getMessage());
        }
        return list;
    }

    private void bindBookFields(PreparedStatement ps, Book book) throws SQLException {
        ps.setString(1, book.getTitle());
        ps.setString(2, book.getAuthor());
        ps.setString(3, book.getIsbn());
        ps.setString(4, book.getCategory());
        ps.setString(5, book.getPublisher());
        ps.setInt(6, book.getPublicationYear());
        ps.setString(7, book.getRackLocation());
    }

    private Book mapBook(ResultSet rs) throws SQLException {
        return new Book(
                rs.getInt("id"),
                rs.getString("title"),
                rs.getString("author"),
                rs.getString("isbn"),
                rs.getString("category"),
                rs.getString("publisher"),
                rs.getInt("publication_year"),
                rs.getString("rack_location"),
                rs.getInt("total_copies"),
                rs.getInt("available_copies")
        );
    }

    public boolean insertStudent(Student student) {
        String sql = "INSERT INTO students(name, student_id, email, phone, department, active) VALUES(?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindStudentFields(ps, student);
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) student.setId(keys.getInt(1));
            return true;
        } catch (SQLException e) {
            printSqlError(e, "A student with that ID already exists.");
            return false;
        }
    }

    public boolean updateStudent(Student student) {
        String sql = "UPDATE students SET name=?, student_id=?, email=?, phone=?, department=?, active=? WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bindStudentFields(ps, student);
            ps.setInt(7, student.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            printSqlError(e, "A student with that ID already exists.");
            return false;
        }
    }

    public boolean deleteStudent(int id) {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM students WHERE id=?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("  DB error: " + e.getMessage());
            return false;
        }
    }

    public Student getStudentById(int id) {
        String sql = "SELECT * FROM students WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapStudent(rs);
        } catch (SQLException e) {
            System.out.println("  DB error: " + e.getMessage());
        }
        return null;
    }

    public List<Student> getAllStudents() {
        List<Student> list = new ArrayList<>();
        try (ResultSet rs = conn.createStatement().executeQuery("SELECT * FROM students ORDER BY name")) {
            while (rs.next()) list.add(mapStudent(rs));
        } catch (SQLException e) {
            System.out.println("  DB error: " + e.getMessage());
        }
        return list;
    }

    public List<Student> searchStudents(String keyword) {
        List<Student> list = new ArrayList<>();
        String sql = """
                SELECT * FROM students
                WHERE LOWER(name) LIKE ? OR LOWER(student_id) LIKE ? OR LOWER(email) LIKE ?
                   OR LOWER(phone) LIKE ? OR LOWER(department) LIKE ?
                ORDER BY name""";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            String kw = "%" + keyword.toLowerCase() + "%";
            for (int i = 1; i <= 5; i++) ps.setString(i, kw);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapStudent(rs));
        } catch (SQLException e) {
            System.out.println("  DB error: " + e.getMessage());
        }
        return list;
    }

    private void bindStudentFields(PreparedStatement ps, Student student) throws SQLException {
        ps.setString(1, student.getName());
        ps.setString(2, student.getStudentId());
        ps.setString(3, student.getEmail());
        ps.setString(4, student.getPhone());
        ps.setString(5, student.getDepartment());
        ps.setInt(6, student.isActive() ? 1 : 0);
    }

    private Student mapStudent(ResultSet rs) throws SQLException {
        return new Student(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("student_id"),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("department"),
                rs.getInt("active") == 1
        );
    }

    public boolean insertTransaction(Transaction t) {
        String sql = "INSERT INTO transactions(book_id, student_id, issue_date, due_date, status, renewals) VALUES(?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, t.getBookId());
            ps.setInt(2, t.getStudentId());
            ps.setString(3, t.getIssueDate().toString());
            ps.setString(4, t.getDueDate().toString());
            ps.setString(5, t.getStatus());
            ps.setInt(6, t.getRenewals());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) t.setId(keys.getInt(1));
            return true;
        } catch (SQLException e) {
            System.out.println("  DB error: " + e.getMessage());
            return false;
        }
    }

    public boolean updateTransaction(Transaction t) {
        String sql = "UPDATE transactions SET status=?, due_date=?, return_date=?, renewals=? WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, t.getStatus());
            ps.setString(2, t.getDueDate().toString());
            ps.setString(3, t.getReturnDate() != null ? t.getReturnDate().toString() : null);
            ps.setInt(4, t.getRenewals());
            ps.setInt(5, t.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("  DB error: " + e.getMessage());
            return false;
        }
    }

    public Transaction getTransactionById(int id) {
        String sql = "SELECT * FROM transactions WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapTransaction(rs);
        } catch (SQLException e) {
            System.out.println("  DB error: " + e.getMessage());
        }
        return null;
    }

    public List<Transaction> getActiveTransactions() {
        return getTransactionsBySql("SELECT * FROM transactions WHERE status='ISSUED' ORDER BY due_date");
    }

    public List<Transaction> getOverdueTransactions() {
        return getTransactionsBySql("SELECT * FROM transactions WHERE status='ISSUED' AND due_date < date('now') ORDER BY due_date");
    }

    public List<Transaction> getTransactionsByStudent(int studentId) {
        List<Transaction> list = new ArrayList<>();
        String sql = "SELECT * FROM transactions WHERE student_id=? ORDER BY issue_date DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapTransaction(rs));
        } catch (SQLException e) {
            System.out.println("  DB error: " + e.getMessage());
        }
        return list;
    }

    public boolean hasActiveIssue(int bookId, int studentId) {
        String sql = "SELECT COUNT(*) FROM transactions WHERE book_id=? AND student_id=? AND status='ISSUED'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            ps.setInt(2, studentId);
            ResultSet rs = ps.executeQuery();
            return rs.getInt(1) > 0;
        } catch (SQLException e) {
            System.out.println("  DB error: " + e.getMessage());
        }
        return false;
    }

    public int countActiveIssuesForStudent(int studentId) {
        return count("SELECT COUNT(*) FROM transactions WHERE student_id=? AND status='ISSUED'", studentId);
    }

    public int countActiveIssuesForBook(int bookId) {
        return count("SELECT COUNT(*) FROM transactions WHERE book_id=? AND status='ISSUED'", bookId);
    }

    public int countBooks() { return count("SELECT COUNT(*) FROM books"); }
    public int countStudents() { return count("SELECT COUNT(*) FROM students"); }
    public int countActiveIssues() { return count("SELECT COUNT(*) FROM transactions WHERE status='ISSUED'"); }
    public int countOverdueIssues() { return count("SELECT COUNT(*) FROM transactions WHERE status='ISSUED' AND due_date < date('now')"); }

    private List<Transaction> getTransactionsBySql(String sql) {
        List<Transaction> list = new ArrayList<>();
        try (ResultSet rs = conn.createStatement().executeQuery(sql)) {
            while (rs.next()) list.add(mapTransaction(rs));
        } catch (SQLException e) {
            System.out.println("  DB error: " + e.getMessage());
        }
        return list;
    }

    private int count(String sql) {
        try (ResultSet rs = conn.createStatement().executeQuery(sql)) {
            return rs.getInt(1);
        } catch (SQLException e) {
            System.out.println("  DB error: " + e.getMessage());
            return 0;
        }
    }

    private int count(String sql, int id) {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            return rs.getInt(1);
        } catch (SQLException e) {
            System.out.println("  DB error: " + e.getMessage());
            return 0;
        }
    }

    private Transaction mapTransaction(ResultSet rs) throws SQLException {
        String retDate = rs.getString("return_date");
        String dueDate = rs.getString("due_date");
        LocalDate issueDate = LocalDate.parse(rs.getString("issue_date"));
        return new Transaction(
                rs.getInt("id"),
                rs.getInt("book_id"),
                rs.getInt("student_id"),
                issueDate,
                dueDate != null ? LocalDate.parse(dueDate) : issueDate.plusDays(14),
                retDate != null ? LocalDate.parse(retDate) : null,
                rs.getString("status"),
                rs.getInt("renewals")
        );
    }

    private void printSqlError(SQLException e, String uniqueMessage) {
        if (e.getMessage() != null && e.getMessage().contains("UNIQUE")) {
            System.out.println("  " + uniqueMessage);
        } else {
            System.out.println("  DB error: " + e.getMessage());
        }
    }

    public synchronized void runInTransaction(DbWork work) {
        boolean previousAutoCommit;
        try {
            previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            work.run();
            conn.commit();
            conn.setAutoCommit(previousAutoCommit);
        } catch (Exception e) {
            try {
                conn.rollback();
            } catch (SQLException rollbackError) {
                e.addSuppressed(rollbackError);
            }
            try {
                conn.setAutoCommit(true);
            } catch (SQLException ignored) {
            }
            if (e instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    @FunctionalInterface
    public interface DbWork {
        void run() throws Exception;
    }

    public void close() {
        try {
            if (conn != null && !conn.isClosed()) conn.close();
        } catch (SQLException e) {
            System.out.println("Error closing DB: " + e.getMessage());
        }
    }
}

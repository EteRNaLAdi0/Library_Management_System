CREATE DATABASE IF NOT EXISTS library_management
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE library_management;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS activity_logs;
DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS fines;
DROP TABLE IF EXISTS issued_books;
DROP TABLE IF EXISTS books;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS admins;
DROP TABLE IF EXISTS students;
DROP TABLE IF EXISTS users;
SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('ADMIN', 'STUDENT') NOT NULL,
    status ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    reset_token VARCHAR(120),
    reset_token_expires DATETIME,
    last_login DATETIME,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE admins (
    admin_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    phone VARCHAR(20),
    designation VARCHAR(80) DEFAULT 'Librarian',
    CONSTRAINT fk_admin_user
        FOREIGN KEY (user_id) REFERENCES users(user_id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE students (
    student_id VARCHAR(20) PRIMARY KEY,
    user_id INT UNIQUE,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    phone VARCHAR(20),
    course VARCHAR(80) NOT NULL,
    semester TINYINT NOT NULL,
    status ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_student_semester CHECK (semester BETWEEN 1 AND 12),
    CONSTRAINT fk_student_user
        FOREIGN KEY (user_id) REFERENCES users(user_id)
        ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE categories (
    category_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(80) NOT NULL UNIQUE,
    description VARCHAR(255)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE books (
    book_id INT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(180) NOT NULL,
    author VARCHAR(120) NOT NULL,
    category_id INT NOT NULL,
    isbn VARCHAR(30) NOT NULL UNIQUE,
    quantity INT NOT NULL DEFAULT 1,
    available_quantity INT NOT NULL DEFAULT 1,
    shelf_number VARCHAR(30) NOT NULL,
    published_year YEAR,
    qr_code_value VARCHAR(120) NOT NULL UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_book_quantity CHECK (quantity >= 0),
    CONSTRAINT chk_book_available CHECK (available_quantity >= 0 AND available_quantity <= quantity),
    CONSTRAINT fk_book_category
        FOREIGN KEY (category_id) REFERENCES categories(category_id)
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE issued_books (
    issue_id INT AUTO_INCREMENT PRIMARY KEY,
    book_id INT NOT NULL,
    student_id VARCHAR(20) NOT NULL,
    issue_date DATE NOT NULL,
    due_date DATE NOT NULL,
    return_date DATE,
    status ENUM('ISSUED', 'RETURNED', 'OVERDUE') NOT NULL DEFAULT 'ISSUED',
    renew_count TINYINT NOT NULL DEFAULT 0,
    issued_by INT,
    returned_to INT,
    active_issue_key VARCHAR(80)
        GENERATED ALWAYS AS (
            CASE
                WHEN status IN ('ISSUED', 'OVERDUE') THEN CONCAT(book_id, '#', student_id)
                ELSE NULL
            END
        ) STORED,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_issue_dates CHECK (due_date >= issue_date),
    CONSTRAINT chk_return_date CHECK (return_date IS NULL OR return_date >= issue_date),
    CONSTRAINT chk_renew_count CHECK (renew_count >= 0),
    CONSTRAINT fk_issue_book
        FOREIGN KEY (book_id) REFERENCES books(book_id),
    CONSTRAINT fk_issue_student
        FOREIGN KEY (student_id) REFERENCES students(student_id),
    CONSTRAINT fk_issue_admin
        FOREIGN KEY (issued_by) REFERENCES admins(admin_id)
        ON DELETE SET NULL,
    CONSTRAINT fk_return_admin
        FOREIGN KEY (returned_to) REFERENCES admins(admin_id)
        ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE fines (
    fine_id INT AUTO_INCREMENT PRIMARY KEY,
    issue_id INT NOT NULL UNIQUE,
    student_id VARCHAR(20) NOT NULL,
    amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    status ENUM('PENDING', 'PAID', 'WAIVED') NOT NULL DEFAULT 'PENDING',
    calculated_on DATE NOT NULL,
    paid_at DATETIME,
    CONSTRAINT chk_fine_amount CHECK (amount >= 0),
    CONSTRAINT fk_fine_issue
        FOREIGN KEY (issue_id) REFERENCES issued_books(issue_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_fine_student
        FOREIGN KEY (student_id) REFERENCES students(student_id)
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE notifications (
    notification_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT,
    title VARCHAR(120) NOT NULL,
    message VARCHAR(500) NOT NULL,
    type ENUM('INFO', 'DUE', 'OVERDUE', 'FINE', 'SYSTEM') NOT NULL DEFAULT 'INFO',
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notification_user
        FOREIGN KEY (user_id) REFERENCES users(user_id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE activity_logs (
    log_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT,
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id VARCHAR(60),
    details VARCHAR(500),
    ip_address VARCHAR(45),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_log_user
        FOREIGN KEY (user_id) REFERENCES users(user_id)
        ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_books_title ON books(title);
CREATE INDEX idx_books_author ON books(author);
CREATE INDEX idx_books_category ON books(category_id);
CREATE INDEX idx_students_course ON students(course);
CREATE INDEX idx_issued_status_due ON issued_books(status, due_date);
CREATE INDEX idx_issued_student ON issued_books(student_id);
CREATE INDEX idx_notifications_user_read ON notifications(user_id, is_read);
CREATE UNIQUE INDEX idx_one_active_issue_per_student_book ON issued_books(active_issue_key);

INSERT INTO users (user_id, email, password_hash, role, status) VALUES
(1, 'admin@library.com', 'demo:admin123', 'ADMIN', 'ACTIVE'),
(2, 'librarian@library.com', 'demo:admin123', 'ADMIN', 'ACTIVE'),
(3, 'rahul@student.com', 'demo:student123', 'STUDENT', 'ACTIVE'),
(4, 'ananya@student.com', 'demo:student123', 'STUDENT', 'ACTIVE'),
(5, 'meera@student.com', 'demo:student123', 'STUDENT', 'ACTIVE');

INSERT INTO admins (admin_id, user_id, name, phone, designation) VALUES
(1, 1, 'Aarav Sharma', '9876543210', 'Head Librarian'),
(2, 2, 'Nisha Rao', '9876543211', 'Assistant Librarian');

INSERT INTO students (student_id, user_id, name, email, phone, course, semester, status) VALUES
('STU1001', 3, 'Rahul Verma', 'rahul@student.com', '9000010001', 'B.Tech CSE', 4, 'ACTIVE'),
('STU1002', 4, 'Ananya Iyer', 'ananya@student.com', '9000010002', 'BCA', 2, 'ACTIVE'),
('STU1003', 5, 'Meera Nair', 'meera@student.com', '9000010003', 'MCA', 1, 'ACTIVE'),
('STU1004', NULL, 'Kabir Khan', 'kabir@student.com', '9000010004', 'B.Tech IT', 6, 'ACTIVE'),
('STU1005', NULL, 'Priya Menon', 'priya@student.com', '9000010005', 'B.Sc Data Science', 3, 'ACTIVE');

INSERT INTO categories (category_id, name, description) VALUES
(1, 'Computer Science', 'Programming, systems, databases, and software engineering'),
(2, 'Mathematics', 'Discrete math, algebra, calculus, statistics'),
(3, 'Literature', 'Fiction, poetry, and drama'),
(4, 'Management', 'Business, finance, and operations'),
(5, 'Science', 'Physics, chemistry, and general science');

INSERT INTO books
(book_id, title, author, category_id, isbn, quantity, available_quantity, shelf_number, published_year, qr_code_value)
VALUES
(1, 'Database System Concepts', 'Abraham Silberschatz', 1, '9780073523323', 6, 4, 'CS-A1', 2019, 'LIB-BOOK-0001'),
(2, 'Clean Code', 'Robert C. Martin', 1, '9780132350884', 5, 4, 'CS-A2', 2008, 'LIB-BOOK-0002'),
(3, 'Introduction to Algorithms', 'Thomas H. Cormen', 1, '9780262046305', 4, 3, 'CS-A3', 2022, 'LIB-BOOK-0003'),
(4, 'Discrete Mathematics and Its Applications', 'Kenneth H. Rosen', 2, '9781259676512', 5, 5, 'MATH-B1', 2018, 'LIB-BOOK-0004'),
(5, 'The Pragmatic Programmer', 'Andrew Hunt', 1, '9780135957059', 4, 4, 'CS-A4', 2019, 'LIB-BOOK-0005'),
(6, 'To Kill a Mockingbird', 'Harper Lee', 3, '9780061120084', 3, 2, 'LIT-C1', 1960, 'LIB-BOOK-0006'),
(7, 'Principles of Management', 'P. C. Tripathi', 4, '9780070140981', 7, 7, 'MGT-D1', 2021, 'LIB-BOOK-0007'),
(8, 'Fundamentals of Physics', 'Halliday Resnick Walker', 5, '9781119801141', 5, 4, 'SCI-E1', 2021, 'LIB-BOOK-0008'),
(9, 'Operating System Concepts', 'Abraham Silberschatz', 1, '9781119800361', 4, 4, 'CS-A5', 2021, 'LIB-BOOK-0009'),
(10, 'Data Mining Concepts and Techniques', 'Jiawei Han', 1, '9780123814791', 3, 3, 'CS-A6', 2011, 'LIB-BOOK-0010');

INSERT INTO issued_books
(issue_id, book_id, student_id, issue_date, due_date, return_date, status, renew_count, issued_by, returned_to)
VALUES
(1, 1, 'STU1001', DATE_SUB(CURDATE(), INTERVAL 18 DAY), DATE_SUB(CURDATE(), INTERVAL 4 DAY), NULL, 'OVERDUE', 0, 1, NULL),
(2, 2, 'STU1001', DATE_SUB(CURDATE(), INTERVAL 3 DAY), DATE_ADD(CURDATE(), INTERVAL 11 DAY), NULL, 'ISSUED', 0, 1, NULL),
(3, 3, 'STU1002', DATE_SUB(CURDATE(), INTERVAL 8 DAY), DATE_ADD(CURDATE(), INTERVAL 6 DAY), NULL, 'ISSUED', 1, 2, NULL),
(4, 6, 'STU1003', DATE_SUB(CURDATE(), INTERVAL 20 DAY), DATE_SUB(CURDATE(), INTERVAL 6 DAY), CURDATE(), 'RETURNED', 0, 1, 2),
(5, 8, 'STU1004', DATE_SUB(CURDATE(), INTERVAL 15 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), NULL, 'OVERDUE', 0, 2, NULL);

INSERT INTO fines (issue_id, student_id, amount, status, calculated_on, paid_at) VALUES
(1, 'STU1001', 20.00, 'PENDING', CURDATE(), NULL),
(4, 'STU1003', 30.00, 'PAID', CURDATE(), NOW()),
(5, 'STU1004', 5.00, 'PENDING', CURDATE(), NULL);

INSERT INTO notifications (user_id, title, message, type) VALUES
(3, 'Book overdue', 'Database System Concepts is overdue. Please return it soon.', 'OVERDUE'),
(4, 'Due date reminder', 'Introduction to Algorithms is due soon.', 'DUE'),
(1, 'Low availability', 'Some popular books have low available quantity.', 'SYSTEM');

INSERT INTO activity_logs (user_id, action, entity_type, entity_id, details, ip_address) VALUES
(1, 'LOGIN', 'users', '1', 'Admin signed in', '127.0.0.1'),
(1, 'ISSUE_BOOK', 'issued_books', '1', 'Issued Database System Concepts to STU1001', '127.0.0.1'),
(2, 'RETURN_BOOK', 'issued_books', '4', 'Returned To Kill a Mockingbird from STU1003', '127.0.0.1');

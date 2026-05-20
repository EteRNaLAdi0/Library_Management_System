# Library Management System

Modern library management web application with:

- Frontend: HTML, CSS, JavaScript
- Backend: Java only, using `HttpServer` controllers and JDBC
- Database: MySQL with primary keys, foreign keys, constraints, indexes, and seeded sample data

## Demo Login

After importing `database/schema.sql`:

- Admin: `admin@library.com` / `admin123`
- Student: `rahul@student.com` / `student123`

## Run Setup

1. Import the MySQL database:

```bash
mysql -u root -p < database/schema.sql
```

2. Set database credentials.

PowerShell:

```powershell
$env:DB_USER="root"
$env:DB_PASSWORD="your_mysql_password"
$env:DB_URL="jdbc:mysql://localhost:3306/library_management?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
```

3. Start the Java backend and frontend server:

```bash
mvn compile exec:java
```

4. Open:

```text
http://localhost:8080
```

No `npm install` is required. The frontend is static HTML/CSS/JS and is served by the Java backend.

## Features

- Admin login, student login, registration, forgot password demo flow
- Admin dashboard with total books, issued books, returned books, overdue books, total students
- Student dashboard with borrowed books, due dates, fine status, and book search
- Book CRUD with category/author filters, availability status, shelf number, published year, and QR display
- Student CRUD with course and semester fields
- Issue/return workflow with due dates, overdue alerts, and fine calculation
- Notifications and activity logs
- CSV/Excel-compatible report export
- Dark/light mode
- Responsive dashboard layout

## Project Structure

```text
frontend/
|-- index.html
|-- styles.css
`-- app.js

database/
`-- schema.sql

src/com/library/
|-- config/
|   `-- AppConfig.java
|-- web/
|   |-- LibraryWebServer.java
|   |-- controllers/
|   |-- core/
|   |-- data/
|   |-- middleware/
|   `-- security/
|-- models/
|-- services/
|-- storage/
`-- Main.java
```

## Java Backend Routes

Full API documentation is in [docs/API.md](C:\Users\adiam\Downloads\LibraryManagementSystem\docs\API.md).

Main route groups:

- `/api/auth/*`
- `/api/dashboard/*`
- `/api/books`
- `/api/students`
- `/api/issued-books`
- `/api/notifications`
- `/api/activity-logs`
- `/api/reports/*`

## DBMS Design

The required MySQL tables are implemented in [database/schema.sql](C:\Users\adiam\Downloads\LibraryManagementSystem\database\schema.sql):

- `users`
- `students`
- `admins`
- `books`
- `categories`
- `issued_books`
- `fines`
- `notifications`
- `activity_logs`

ER diagram description is in [docs/ER_DIAGRAM.md](C:\Users\adiam\Downloads\LibraryManagementSystem\docs\ER_DIAGRAM.md).

## Notes

- The previous console/Swing code is still present, but the active web backend is Java-only under `src/com/library/web`.
- The database is not empty after import; the schema file includes admins, students, categories, books, issued books, fines, notifications, and activity logs.

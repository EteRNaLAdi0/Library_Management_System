# API Documentation

Base URL:

```text
http://localhost:8080/api
```

Authenticated requests use:

```text
Authorization: Bearer <token>
```

## Auth

`POST /auth/admin-login`

Form fields: `email`, `password`

`POST /auth/student-login`

Form fields: `email`, `password`

`POST /auth/register`

Form fields: `studentId`, `name`, `email`, `phone`, `course`, `semester`, `password`

`POST /auth/forgot-password`

Form fields: `email`

`GET /auth/me`

Returns the current session user.

## Dashboard

`GET /dashboard/admin`

Admin only. Returns total books, issued books, returned books, overdue books, total students, pending fine, notifications, and activity logs.

`GET /dashboard/student`

Student only. Returns borrowed books, due dates, fine status, and available books.

## Books

`GET /books?search=&category=&author=&page=1&limit=10`

Admin or student. Supports search, category filter, author filter, and pagination.

`POST /books`

Admin only. Form fields: `title`, `author`, `category`, `isbn`, `quantity`, `shelfNumber`, `publishedYear`

`PUT /books/{bookId}`

Admin only. Same form fields as create.

`DELETE /books/{bookId}`

Admin only. Blocks deletion when active issues or history exist.

`GET /books/{bookId}/qr`

Returns an SVG QR-style code.

`GET /categories`

Returns category list.

## Students

`GET /students?search=&page=1&limit=10`

Admin only.

`POST /students`

Admin only. Form fields: `studentId`, `name`, `email`, `phone`, `course`, `semester`, `password`

`PUT /students/{studentId}`

Admin only. Form fields: `name`, `email`, `phone`, `course`, `semester`, `status`

`DELETE /students/{studentId}`

Admin only. Blocks deletion when active issues or history exist.

## Issue / Return

`GET /issued-books?status=ISSUED`

Admin only. Status can be empty, `ISSUED`, `OVERDUE`, or `RETURNED`.

`POST /issued-books`

Admin only. Form fields: `bookId`, `studentId`

`POST /issued-books/{issueId}/return`

Admin only. Calculates fine at Rs. 5/day when overdue.

## Notifications And Logs

`GET /notifications`

Returns notifications for the logged-in user.

`GET /activity-logs`

Admin only.

## Reports

`GET /reports/books.csv`

Admin only. Downloads books CSV.

`GET /reports/students.xls`

Admin only. Downloads Excel-compatible student report.

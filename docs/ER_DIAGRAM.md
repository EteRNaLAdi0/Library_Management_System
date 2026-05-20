# ER Diagram Description

## Entities

`users`

Stores login credentials and role. A user can be an admin or student.

`admins`

Stores admin profile data. Each admin belongs to one user account.

Relationship: `users.user_id` 1-to-1 `admins.user_id`

`students`

Stores student profile data such as course and semester. A student can optionally have one user account.

Relationship: `users.user_id` 1-to-1 `students.user_id`

`categories`

Stores book categories.

`books`

Stores book inventory. Each book belongs to one category.

Relationship: `categories.category_id` 1-to-many `books.category_id`

`issued_books`

Stores book issue and return records.

Relationships:

- `books.book_id` 1-to-many `issued_books.book_id`
- `students.student_id` 1-to-many `issued_books.student_id`
- `admins.admin_id` 1-to-many `issued_books.issued_by`
- `admins.admin_id` 1-to-many `issued_books.returned_to`

`fines`

Stores fine records generated from overdue returned books.

Relationships:

- `issued_books.issue_id` 1-to-1 `fines.issue_id`
- `students.student_id` 1-to-many `fines.student_id`

`notifications`

Stores user notifications.

Relationship: `users.user_id` 1-to-many `notifications.user_id`

`activity_logs`

Stores audit events for admin/student actions.

Relationship: `users.user_id` 1-to-many `activity_logs.user_id`

## Cardinality Summary

- One category has many books.
- One student can have many issued book records.
- One book can appear in many issued book records over time.
- One issue can have one fine.
- One user can have many notifications and activity logs.

## Constraints Used

- Primary keys on every table.
- Foreign keys for all relationships.
- Unique constraints on `users.email`, `students.email`, `students.student_id`, `books.isbn`, and `books.qr_code_value`.
- Check constraints for semester, quantity, available quantity, issue dates, renew count, and fine amount.
- Generated column plus unique index prevents the same student from actively holding the same book twice.

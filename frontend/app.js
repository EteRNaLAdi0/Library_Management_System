const state = {
    token: localStorage.getItem("libraryToken") || "",
    user: JSON.parse(localStorage.getItem("libraryUser") || "null"),
    role: localStorage.getItem("libraryRole") || "",
    booksPage: 1,
    studentsPage: 1,
    categories: []
};

document.addEventListener("DOMContentLoaded", () => {
    bindAuth();
    bindShell();
    bindTables();
    if (state.token && state.user) showApp();
});

function bindAuth() {
    document.querySelectorAll(".auth-tab").forEach((button) => {
        button.addEventListener("click", () => {
            document.querySelectorAll(".auth-tab").forEach((tab) => tab.classList.toggle("active", tab === button));
            document.querySelectorAll(".auth-form").forEach((form) => form.classList.toggle("active", form.id === button.dataset.auth));
        });
    });

    document.getElementById("admin-login").addEventListener("submit", (event) => login(event, "/api/auth/admin-login"));
    document.getElementById("student-login").addEventListener("submit", (event) => login(event, "/api/auth/student-login"));
    document.getElementById("register").addEventListener("submit", registerStudent);
    document.getElementById("forgot").addEventListener("submit", forgotPassword);
}

function bindShell() {
    document.querySelectorAll(".nav-tab").forEach((button) => {
        button.addEventListener("click", () => switchView(button.dataset.view, button.textContent));
    });
    document.getElementById("logout-btn").addEventListener("click", logout);
    document.getElementById("theme-toggle").addEventListener("click", () => {
        document.body.classList.toggle("dark");
        document.getElementById("theme-toggle").textContent = document.body.classList.contains("dark") ? "Light Mode" : "Dark Mode";
    });

    document.getElementById("book-search-btn").addEventListener("click", () => {
        state.booksPage = 1;
        loadBooks();
    });
    document.getElementById("book-category").addEventListener("change", () => {
        state.booksPage = 1;
        loadBooks();
    });
    document.getElementById("add-book-btn").addEventListener("click", () => openBookModal());
    document.getElementById("books-prev").addEventListener("click", () => page("books", -1));
    document.getElementById("books-next").addEventListener("click", () => page("books", 1));

    document.getElementById("student-search-btn").addEventListener("click", () => {
        state.studentsPage = 1;
        loadStudents();
    });
    document.getElementById("add-student-btn").addEventListener("click", () => openStudentModal());
    document.getElementById("students-prev").addEventListener("click", () => page("students", -1));
    document.getElementById("students-next").addEventListener("click", () => page("students", 1));

    document.getElementById("issue-form").addEventListener("submit", issueBook);
    document.getElementById("issue-status").addEventListener("change", loadIssuedBooks);
    document.getElementById("export-books").addEventListener("click", () => download("/api/reports/books.csv", "books.csv"));
    document.getElementById("export-students").addEventListener("click", () => download("/api/reports/students.xls", "students.xls"));
    document.querySelectorAll("[data-close-modal]").forEach((node) => node.addEventListener("click", closeModal));
}

function bindTables() {
    document.getElementById("books-table").addEventListener("click", handleBookAction);
    document.getElementById("students-table").addEventListener("click", handleStudentAction);
    document.getElementById("issued-table").addEventListener("click", handleIssueAction);
}

async function login(event, endpoint) {
    event.preventDefault();
    const values = formValues(event.currentTarget);
    try {
        const data = await request(endpoint, "POST", values, false);
        state.token = data.token;
        state.user = data.user;
        state.role = data.user.role;
        localStorage.setItem("libraryToken", state.token);
        localStorage.setItem("libraryUser", JSON.stringify(state.user));
        localStorage.setItem("libraryRole", state.role);
        showApp();
        toast("Login successful.");
    } catch (error) {
        toast(error.message, true);
    }
}

async function registerStudent(event) {
    event.preventDefault();
    const result = await action(() => request("/api/auth/register", "POST", formValues(event.currentTarget), false), "Registration complete. You can login now.");
    if (result) event.currentTarget.reset();
}

async function forgotPassword(event) {
    event.preventDefault();
    const data = await action(() => request("/api/auth/forgot-password", "POST", formValues(event.currentTarget), false), "Reset token generated.");
    if (data?.resetToken) toast(`Demo reset token: ${data.resetToken}`);
}

function showApp() {
    document.getElementById("auth-screen").classList.add("hidden");
    document.getElementById("app-shell").classList.remove("hidden");
    document.getElementById("role-label").textContent = state.role === "ADMIN" ? "Admin Workspace" : "Student Portal";
    document.getElementById("user-pill").textContent = `${state.user.name || state.user.email} (${state.role})`;
    document.querySelectorAll(".admin-only").forEach((node) => node.classList.toggle("hidden", state.role !== "ADMIN"));
    document.querySelectorAll(".student-only").forEach((node) => node.classList.toggle("hidden", state.role !== "STUDENT"));
    switchView("dashboard", "Dashboard");
    loadCommon();
}

function logout() {
    localStorage.removeItem("libraryToken");
    localStorage.removeItem("libraryUser");
    localStorage.removeItem("libraryRole");
    location.reload();
}

function switchView(view, title) {
    document.querySelectorAll(".view").forEach((section) => section.classList.toggle("active", section.id === view));
    document.querySelectorAll(".nav-tab").forEach((tab) => tab.classList.toggle("active", tab.dataset.view === view));
    document.getElementById("view-title").textContent = title;
    if (view === "dashboard") loadDashboard();
    if (view === "books") loadBooks();
    if (view === "students") loadStudents();
    if (view === "circulation") loadIssuedBooks();
    if (view === "my-library") loadStudentDashboard();
    if (view === "notifications") loadNotifications();
    if (view === "logs") loadLogs();
}

async function loadCommon() {
    await Promise.all([loadCategories(), loadDashboard(), loadBooks(), loadNotifications()]);
    if (state.role === "ADMIN") await Promise.all([loadStudents(), loadIssuedBooks(), loadLogs()]);
    if (state.role === "STUDENT") await loadStudentDashboard();
}

async function loadDashboard() {
    if (state.role === "ADMIN") {
        const data = await api("/api/dashboard/admin");
        renderMetrics([
            ["Total Books", data.totalBooks, "accent-blue"],
            ["Issued Books", data.issuedBooks, "accent-amber"],
            ["Returned Books", data.returnedBooks, "accent-green"],
            ["Overdue Books", data.overdueBooks, "accent-red"],
            ["Total Students", data.totalStudents, "accent-violet"]
        ]);
        renderActivity("activity-preview", data.activityLogs || []);
        const overdue = await api("/api/issued-books?status=OVERDUE");
        renderIssuedTable("overdue-preview", overdue.issuedBooks || [], false);
    } else {
        const data = await api("/api/dashboard/student");
        renderMetrics([
            ["Borrowed Books", data.borrowedBooks.length, "accent-blue"],
            ["Pending Fines", fineTotal(data.fineStatus), "accent-red"],
            ["Available Books", data.availableBooks.length, "accent-green"]
        ]);
        renderTable("overdue-preview", ["Book", "Due Date", "Fine"], data.borrowedBooks.map((book) => [book.title, book.due_date, `Rs. ${book.fine}`]));
        renderActivity("activity-preview", data.availableBooks.map((book) => ({ action: book.title, details: `${book.author} - ${book.category}` })));
    }
}

async function loadStudentDashboard() {
    const data = await api("/api/dashboard/student");
    renderTable("borrowed-table", ["Book", "Author", "Category", "Issue Date", "Due Date", "Status", "Fine"],
        data.borrowedBooks.map((book) => [book.title, book.author, book.category, book.issue_date, book.due_date, book.status, `Rs. ${book.fine}`]));
    renderTable("fine-table", ["Book", "Amount", "Status", "Calculated On"],
        data.fineStatus.map((fine) => [fine.title, `Rs. ${fine.amount}`, fine.status, fine.calculated_on]));
}

async function loadCategories() {
    const data = await api("/api/categories");
    state.categories = data.categories || [];
    const options = `<option value="">All categories</option>${state.categories.map((category) => `<option>${escapeHtml(category.name)}</option>`).join("")}`;
    document.getElementById("book-category").innerHTML = options;
}

async function loadBooks() {
    const params = new URLSearchParams({
        page: state.booksPage,
        limit: 10,
        search: document.getElementById("book-search").value,
        author: document.getElementById("book-author").value,
        category: document.getElementById("book-category").value
    });
    const data = await api(`/api/books?${params}`);
    state.books = data.books || [];
    renderBooks(data.books || []);
    document.getElementById("books-page").textContent = `Page ${state.booksPage}`;
}

function renderBooks(books) {
    const rows = books.map((book) => [
        book.book_id,
        book.title,
        book.author,
        book.category,
        book.isbn,
        `${book.available_quantity}/${book.quantity}`,
        book.shelf_number,
        book.availability_status,
        bookActions(book)
    ]);
    renderTable("books-table", ["ID", "Title", "Author", "Category", "ISBN", "Available", "Shelf", "Status", "Actions"], rows, true);
}

async function loadStudents() {
    if (state.role !== "ADMIN") return;
    const params = new URLSearchParams({ page: state.studentsPage, limit: 10, search: document.getElementById("student-search").value });
    const data = await api(`/api/students?${params}`);
    state.students = data.students || [];
    const rows = (data.students || []).map((student) => [
        student.student_id,
        student.name,
        student.email,
        student.phone,
        student.course,
        student.semester,
        student.status,
        studentActions(student)
    ]);
    renderTable("students-table", ["Student ID", "Name", "Email", "Phone", "Course", "Sem", "Status", "Actions"], rows, true);
    document.getElementById("students-page").textContent = `Page ${state.studentsPage}`;
}

async function loadIssuedBooks() {
    if (state.role !== "ADMIN") return;
    const status = document.getElementById("issue-status").value;
    const data = await api(`/api/issued-books?status=${encodeURIComponent(status)}`);
    renderIssuedTable("issued-table", data.issuedBooks || [], true);
}

function renderIssuedTable(id, rows, actions) {
    renderTable(id, ["Issue", "Book", "Student", "Issued", "Due", "Status", "Fine", actions ? "Actions" : ""],
        rows.map((issue) => [
            issue.issue_id,
            issue.title,
            `${issue.student_name} (${issue.student_id})`,
            issue.issue_date,
            issue.due_date,
            issue.status,
            `Rs. ${issue.fine || 0}`,
            actions && issue.status !== "RETURNED" ? `<button class="button secondary table-action" data-return="${issue.issue_id}">Return</button>` : ""
        ]), true);
}

async function loadNotifications() {
    const data = await api("/api/notifications");
    renderActivity("notifications-list", data.notifications || [], "title", "message");
}

async function loadLogs() {
    if (state.role !== "ADMIN") return;
    const data = await api("/api/activity-logs");
    renderTable("logs-table", ["Action", "Entity", "Entity ID", "Details", "Created"],
        (data.activityLogs || []).map((log) => [log.action, log.entity_type, log.entity_id, log.details, log.created_at]));
}

function renderMetrics(metrics) {
    document.getElementById("metrics").innerHTML = metrics.map(([label, value, color]) => `
        <article class="metric ${color}">
            <span>${escapeHtml(label)}</span>
            <strong>${escapeHtml(String(value))}</strong>
        </article>
    `).join("");
}

function renderActivity(id, rows, titleKey = "action", detailKey = "details") {
    const node = document.getElementById(id);
    if (!rows.length) {
        node.innerHTML = `<div class="activity-item"><strong>No records</strong><span>Nothing to show yet.</span></div>`;
        return;
    }
    node.innerHTML = rows.map((row) => `
        <div class="activity-item">
            <strong>${escapeHtml(String(row[titleKey] || row.title || "Notification"))}</strong>
            <span>${escapeHtml(String(row[detailKey] || row.message || row.created_at || ""))}</span>
        </div>
    `).join("");
}

function renderTable(id, headers, rows, allowHtml = false) {
    const table = document.getElementById(id);
    const visibleHeaders = headers.filter(Boolean);
    const head = `<thead><tr>${visibleHeaders.map((header) => `<th>${escapeHtml(header)}</th>`).join("")}</tr></thead>`;
    if (!rows.length) {
        table.innerHTML = `${head}<tbody><tr><td class="empty-row" colspan="${visibleHeaders.length}">No records found</td></tr></tbody>`;
        return;
    }
    table.innerHTML = `${head}<tbody>${rows.map((row) => `<tr>${row.filter((_, index) => headers[index]).map((cell, index) => {
        const html = allowHtml && visibleHeaders[index] === "Actions";
        return `<td>${html ? cell : escapeHtml(String(cell ?? ""))}</td>`;
    }).join("")}</tr>`).join("")}</tbody>`;
}

function bookActions(book) {
    const qr = `<button class="button subtle table-action" data-qr="${book.book_id}">QR</button>`;
    if (state.role !== "ADMIN") return qr;
    return `
        <button class="button secondary table-action" data-edit-book="${book.book_id}">Edit</button>
        <button class="button danger table-action" data-delete-book="${book.book_id}">Delete</button>
        ${qr}
    `;
}

function studentActions(student) {
    return `
        <button class="button secondary table-action" data-edit-student="${student.student_id}">Edit</button>
        <button class="button danger table-action" data-delete-student="${student.student_id}">Delete</button>
    `;
}

function openBookModal(book = null) {
    openModal(book ? "Edit Book" : "Add Book", [
        field("title", "Title", book?.title),
        field("author", "Author", book?.author),
        field("category", "Category", book?.category || "Computer Science"),
        field("isbn", "ISBN", book?.isbn),
        field("quantity", "Quantity", book?.quantity || 1, "number"),
        field("shelfNumber", "Shelf Number", book?.shelf_number),
        field("publishedYear", "Published Year", book?.published_year || 2024, "number")
    ], async (values) => {
        const endpoint = book ? `/api/books/${book.book_id}` : "/api/books";
        const method = book ? "PUT" : "POST";
        if (await action(() => request(endpoint, method, values), book ? "Book updated." : "Book added.")) {
            closeModal();
            loadBooks();
        }
    });
}

function openStudentModal(student = null) {
    const fields = [
        field("studentId", "Student ID", student?.student_id, "text", !!student),
        field("name", "Name", student?.name),
        field("email", "Email", student?.email, "email"),
        field("phone", "Phone", student?.phone),
        field("course", "Course", student?.course),
        field("semester", "Semester", student?.semester || 1, "number"),
        field("status", "Status", student?.status || "ACTIVE")
    ];
    if (!student) fields.push(field("password", "Password", "student123", "password"));
    openModal(student ? "Edit Student" : "Add Student", fields, async (values) => {
        const endpoint = student ? `/api/students/${student.student_id}` : "/api/students";
        const method = student ? "PUT" : "POST";
        if (await action(() => request(endpoint, method, values), student ? "Student updated." : "Student added.")) {
            closeModal();
            loadStudents();
        }
    });
}

function field(name, label, value = "", type = "text", readonly = false) {
    return { name, label, value, type, readonly };
}

function openModal(title, fields, onSubmit) {
    document.getElementById("modal-title").textContent = title;
    const form = document.getElementById("modal-form");
    form.innerHTML = fields.map((item) => `
        <label>
            <span>${escapeHtml(item.label)}</span>
            <input name="${escapeHtml(item.name)}" type="${item.type}" value="${escapeAttr(item.value ?? "")}" ${item.readonly ? "readonly" : ""} required>
        </label>
    `).join("") + `
        <div class="modal-actions">
            <button type="button" class="button subtle" data-close-modal>Cancel</button>
            <button type="submit" class="button primary">Save</button>
        </div>
    `;
    form.querySelector("[data-close-modal]").addEventListener("click", closeModal);
    form.onsubmit = async (event) => {
        event.preventDefault();
        await onSubmit(formValues(form));
    };
    document.getElementById("modal").classList.remove("hidden");
}

function closeModal() {
    document.getElementById("modal").classList.add("hidden");
    document.getElementById("modal-form").onsubmit = null;
}

async function handleBookAction(event) {
    const button = event.target.closest("button");
    if (!button) return;
    if (button.dataset.editBook) {
        const book = rowBook(Number(button.dataset.editBook));
        openBookModal(book);
    }
    if (button.dataset.deleteBook && confirm("Delete this book?")) {
        await action(() => api(`/api/books/${button.dataset.deleteBook}`, { method: "DELETE" }), "Book deleted.");
        loadBooks();
    }
    if (button.dataset.qr) showQr(button.dataset.qr);
}

async function handleStudentAction(event) {
    const button = event.target.closest("button");
    if (!button) return;
    if (button.dataset.editStudent) {
        const student = rowStudent(button.dataset.editStudent);
        openStudentModal(student);
    }
    if (button.dataset.deleteStudent && confirm("Delete this student?")) {
        await action(() => api(`/api/students/${button.dataset.deleteStudent}`, { method: "DELETE" }), "Student deleted.");
        loadStudents();
    }
}

async function handleIssueAction(event) {
    const button = event.target.closest("button[data-return]");
    if (!button) return;
    if (await action(() => request(`/api/issued-books/${button.dataset.return}/return`, "POST", {}), "Book returned.")) {
        loadIssuedBooks();
        loadDashboard();
    }
}

async function issueBook(event) {
    event.preventDefault();
    if (await action(() => request("/api/issued-books", "POST", formValues(event.currentTarget)), "Book issued.")) {
        event.currentTarget.reset();
        loadIssuedBooks();
        loadDashboard();
        loadBooks();
    }
}

async function showQr(bookId) {
    const response = await fetch(`/api/books/${bookId}/qr`, { headers: authHeaders() });
    const svg = await response.text();
    document.getElementById("modal-title").textContent = `Book QR - ${bookId}`;
    document.getElementById("modal-form").innerHTML = `<div class="qr-box">${svg}<p>LIB-BOOK-${bookId}</p></div>`;
    document.getElementById("modal").classList.remove("hidden");
}

function rowBook(id) {
    return state.books.find((book) => Number(book.book_id) === id);
}

function rowStudent(id) {
    return state.students.find((student) => student.student_id === id);
}

function page(type, delta) {
    if (type === "books") {
        state.booksPage = Math.max(1, state.booksPage + delta);
        loadBooks();
    } else {
        state.studentsPage = Math.max(1, state.studentsPage + delta);
        loadStudents();
    }
}

async function download(path, filename) {
    try {
        const response = await fetch(path, { headers: authHeaders() });
        if (!response.ok) throw new Error("Export failed.");
        const blob = await response.blob();
        const url = URL.createObjectURL(blob);
        const link = document.createElement("a");
        link.href = url;
        link.download = filename;
        link.click();
        URL.revokeObjectURL(url);
    } catch (error) {
        toast(error.message, true);
    }
}

function formValues(form) {
    return Object.fromEntries(new FormData(form).entries());
}

async function request(path, method, data, needsAuth = true) {
    return api(path, {
        method,
        headers: { ...authHeaders(needsAuth), "Content-Type": "application/x-www-form-urlencoded" },
        body: new URLSearchParams(data).toString()
    });
}

async function api(path, options = {}) {
    options.headers = { ...authHeaders(), ...(options.headers || {}) };
    const response = await fetch(path, options);
    const payload = await response.json().catch(() => ({}));
    if (!response.ok || payload.ok === false) {
        throw new Error(payload.error || `Request failed with ${response.status}`);
    }
    return payload.data || payload;
}

function authHeaders(needsAuth = true) {
    return needsAuth && state.token ? { Authorization: `Bearer ${state.token}` } : {};
}

async function action(fn, message) {
    try {
        const result = await fn();
        toast(message);
        return result || true;
    } catch (error) {
        toast(error.message, true);
        return false;
    }
}

function fineTotal(rows) {
    return `Rs. ${rows.reduce((sum, row) => sum + Number(row.amount || 0), 0)}`;
}

function toast(message, error = false) {
    const node = document.getElementById("toast");
    node.textContent = message;
    node.classList.toggle("error", error);
    node.classList.remove("hidden");
    clearTimeout(toast.timer);
    toast.timer = setTimeout(() => node.classList.add("hidden"), 3200);
}

function escapeHtml(value) {
    return String(value)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#039;");
}

function escapeAttr(value) {
    return escapeHtml(value);
}

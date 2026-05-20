package com.library.services;

import com.library.models.Book;
import com.library.models.Student;
import com.library.models.Transaction;
import com.library.storage.DatabaseManager;

import java.time.LocalDate;
import java.util.List;

public class TransactionService {

    private static final int MAX_ACTIVE_BOOKS_PER_STUDENT = 3;

    private final DatabaseManager db;

    public TransactionService(DatabaseManager db) {
        this.db = db;
    }

    public boolean issueBook(int bookId, int studentId) {
        Book book = db.getBookById(bookId);
        if (book == null) {
            System.out.println("  Book not found with ID: " + bookId);
            return false;
        }

        Student student = db.getStudentById(studentId);
        if (student == null) {
            System.out.println("  Student not found with ID: " + studentId);
            return false;
        }
        if (!student.isActive()) {
            System.out.println("  This student account is inactive.");
            return false;
        }
        if (!book.isAvailable()) {
            System.out.println("  Sorry, \"" + book.getTitle() + "\" has no available copies right now.");
            return false;
        }
        if (db.hasActiveIssue(bookId, studentId)) {
            System.out.println("  " + student.getName() + " already has this book issued.");
            return false;
        }
        if (db.countActiveIssuesForStudent(studentId) >= MAX_ACTIVE_BOOKS_PER_STUDENT) {
            System.out.println("  Student has reached the active issue limit of " + MAX_ACTIVE_BOOKS_PER_STUDENT + " books.");
            return false;
        }

        Transaction t = new Transaction(bookId, studentId, LocalDate.now());
        if (!db.insertTransaction(t)) return false;

        book.setAvailableCopies(book.getAvailableCopies() - 1);
        db.updateBookAvailability(book);

        System.out.println("  Book issued successfully!");
        System.out.println("  Transaction ID : " + t.getId());
        System.out.println("  Book           : " + book.getTitle());
        System.out.println("  Student        : " + student.getName());
        System.out.println("  Issue Date     : " + t.getIssueDate());
        System.out.println("  Due Date       : " + t.getDueDate());
        return true;
    }

    public boolean returnBook(int transactionId) {
        Transaction t = db.getTransactionById(transactionId);
        if (t == null) {
            System.out.println("  Transaction not found with ID: " + transactionId);
            return false;
        }
        if (t.getStatus().equals("RETURNED")) {
            System.out.println("  This book has already been returned.");
            return false;
        }

        t.setStatus("RETURNED");
        t.setReturnDate(LocalDate.now());
        db.updateTransaction(t);

        Book book = db.getBookById(t.getBookId());
        if (book != null) {
            book.setAvailableCopies(Math.min(book.getAvailableCopies() + 1, book.getTotalCopies()));
            db.updateBookAvailability(book);
        }

        System.out.println("  Book returned successfully!");
        if (book != null) System.out.println("  Book       : " + book.getTitle());
        System.out.println("  Returned on: " + t.getReturnDate());

        if (t.isOverdue()) {
            System.out.println("  OVERDUE by " + t.getOverdueDays() + " day(s).");
            System.out.println("  Fine due : Rs. " + t.calculateFine());
        } else {
            System.out.println("  Returned on time. No fine.");
        }
        return true;
    }

    public boolean renewBook(int transactionId) {
        Transaction t = db.getTransactionById(transactionId);
        if (t == null) {
            System.out.println("  Transaction not found with ID: " + transactionId);
            return false;
        }
        if (!t.canRenew()) {
            System.out.println("  This transaction cannot be renewed. It may be overdue, returned, or already renewed.");
            return false;
        }
        t.renew();
        boolean success = db.updateTransaction(t);
        if (success) {
            System.out.println("  Book renewed successfully.");
            System.out.println("  New due date: " + t.getDueDate());
        }
        return success;
    }

    public void listActiveIssues() {
        printTransactions(db.getActiveTransactions(), "No books currently issued.");
    }

    public void listOverdueIssues() {
        printTransactions(db.getOverdueTransactions(), "No overdue issues. Nice.");
    }

    public void listStudentHistory(int studentId) {
        Student student = db.getStudentById(studentId);
        if (student == null) {
            System.out.println("  Student not found.");
            return;
        }
        System.out.println("  Borrowing history for: " + student.getName());
        printTransactions(db.getTransactionsByStudent(studentId), "No transactions found.");
    }

    public void printDashboard() {
        List<Transaction> overdue = db.getOverdueTransactions();
        int estimatedFine = overdue.stream().mapToInt(Transaction::calculateFine).sum();
        System.out.println("  Books in catalog       : " + db.countBooks());
        System.out.println("  Registered students    : " + db.countStudents());
        System.out.println("  Active book issues     : " + db.countActiveIssues());
        System.out.println("  Overdue book issues    : " + db.countOverdueIssues());
        System.out.println("  Estimated fine pending : Rs. " + estimatedFine);
    }

    private void printTransactions(List<Transaction> transactions, String emptyMessage) {
        if (transactions.isEmpty()) {
            System.out.println("  " + emptyMessage);
            return;
        }
        System.out.println("  " + "-".repeat(100));
        System.out.printf("  %-8s %-7s %-7s %-12s %-12s %-10s %-8s %s%n",
                "TXN ID", "BookID", "StuID", "Issued", "Due", "Status", "Renew", "Fine");
        System.out.println("  " + "-".repeat(100));
        for (Transaction t : transactions) {
            System.out.printf("  %-8d %-7d %-7d %-12s %-12s %-10s %-8d Rs.%-5d%s%n",
                    t.getId(), t.getBookId(), t.getStudentId(), t.getIssueDate(), t.getDueDate(),
                    t.getStatus(), t.getRenewals(), t.calculateFine(), t.isOverdue() ? " OVERDUE" : "");
        }
        System.out.println("  " + "-".repeat(100));
    }
}

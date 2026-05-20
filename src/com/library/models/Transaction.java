package com.library.models;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Transaction {
    private int id;
    private int bookId;
    private int studentId;
    private LocalDate issueDate;
    private LocalDate dueDate;
    private LocalDate returnDate;
    private String status; // "ISSUED" or "RETURNED"
    private int renewals;

    private static final int LOAN_DAYS = 14;
    private static final int RENEWAL_DAYS = 7;
    private static final int FINE_PER_DAY = 5; // rupees
    private static final int MAX_RENEWALS = 1;

    public Transaction(int bookId, int studentId, LocalDate issueDate) {
        this.bookId = bookId;
        this.studentId = studentId;
        this.issueDate = issueDate;
        this.dueDate = issueDate.plusDays(LOAN_DAYS);
        this.status = "ISSUED";
    }

    public Transaction(int id, int bookId, int studentId, LocalDate issueDate, LocalDate returnDate, String status) {
        this(id, bookId, studentId, issueDate, issueDate.plusDays(LOAN_DAYS), returnDate, status, 0);
    }

    public Transaction(int id, int bookId, int studentId, LocalDate issueDate, LocalDate dueDate,
                       LocalDate returnDate, String status, int renewals) {
        this.id = id;
        this.bookId = bookId;
        this.studentId = studentId;
        this.issueDate = issueDate;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
        this.status = status;
        this.renewals = renewals;
    }

    public int getId()              { return id; }
    public int getBookId()          { return bookId; }
    public int getStudentId()       { return studentId; }
    public LocalDate getIssueDate() { return issueDate; }
    public LocalDate getDueDate()   { return dueDate; }
    public LocalDate getReturnDate(){ return returnDate; }
    public String getStatus()       { return status; }
    public int getRenewals()        { return renewals; }

    public void setId(int id)                       { this.id = id; }
    public void setStatus(String status)            { this.status = status; }
    public void setDueDate(LocalDate dueDate)       { this.dueDate = dueDate; }
    public void setReturnDate(LocalDate returnDate) { this.returnDate = returnDate; }
    public void setRenewals(int renewals)           { this.renewals = renewals; }

    public boolean canRenew() {
        return status.equals("ISSUED") && renewals < MAX_RENEWALS && !isOverdue();
    }

    public void renew() {
        dueDate = dueDate.plusDays(RENEWAL_DAYS);
        renewals++;
    }

    public boolean isOverdue() {
        if (status.equals("RETURNED")) {
            return returnDate != null && returnDate.isAfter(getDueDate());
        }
        return LocalDate.now().isAfter(getDueDate());
    }

    public long getOverdueDays() {
        if (!isOverdue()) return 0;
        LocalDate compareDate = status.equals("RETURNED") ? returnDate : LocalDate.now();
        return ChronoUnit.DAYS.between(getDueDate(), compareDate);
    }

    public int calculateFine() {
        return (int) (getOverdueDays() * FINE_PER_DAY);
    }

    @Override
    public String toString() {
        return String.format("  [TXN:%-3d] BookID:%-4d StudentID:%-4d Issued:%s Due:%s Status:%-10s Renewals:%d%s",
                id, bookId, studentId, issueDate, dueDate, status, renewals,
                isOverdue() ? " [OVERDUE - Fine: Rs." + calculateFine() + "]" : "");
    }
}

package com.library;

import com.library.models.Book;
import com.library.models.Student;
import com.library.models.Transaction;
import com.library.services.BookService;
import com.library.services.StudentService;
import com.library.services.TransactionService;
import com.library.storage.DatabaseManager;
import com.library.utils.ConsoleHelper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;

public class Main {

    private static DatabaseManager db;
    private static BookService bookService;
    private static StudentService studentService;
    private static TransactionService transactionService;
    private static ConsoleHelper console;

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        console = new ConsoleHelper(scanner);

        printBanner();

        db = new DatabaseManager();
        bookService = new BookService(db);
        studentService = new StudentService(db);
        transactionService = new TransactionService(db);

        Runtime.getRuntime().addShutdownHook(new Thread(db::close));

        boolean running = true;
        while (running) {
            printMainMenu();
            int choice = console.readInt("Enter choice: ");
            System.out.println();
            running = handleMainMenu(choice);
            if (running) console.pause();
        }

        System.out.println("\n  Thank you for using the Library Management System. Goodbye!\n");
        scanner.close();
    }

    private static boolean handleMainMenu(int choice) {
        switch (choice) {
            case 1 -> bookMenu();
            case 2 -> studentMenu();
            case 3 -> transactionMenu();
            case 4 -> reportsMenu();
            case 0 -> { return false; }
            default -> System.out.println("  Invalid choice. Please try again.");
        }
        return true;
    }

    private static void bookMenu() {
        printSubMenu("BOOK MANAGEMENT",
                "1. Add new book",
                "2. View all books",
                "3. Search books",
                "4. View book details",
                "5. Update book",
                "6. Delete book");

        int choice = console.readInt("Enter choice: ");
        System.out.println();
        switch (choice) {
            case 1 -> addBookFlow();
            case 2 -> bookService.listAllBooks();
            case 3 -> bookService.searchBooks(console.readLine("Search title/author/ISBN/category/rack: "));
            case 4 -> bookService.printBookDetails(console.readInt("Book ID: "));
            case 5 -> updateBookFlow();
            case 6 -> bookService.deleteBook(console.readInt("Book ID to delete: "));
            default -> System.out.println("  Invalid choice.");
        }
    }

    private static void addBookFlow() {
        System.out.println("  === ADD NEW BOOK ===");
        String title = console.readLine("Title            : ");
        String author = console.readLine("Author           : ");
        String isbn = console.readLine("ISBN             : ");
        String category = console.readLine("Category         : ");
        String publisher = console.readLine("Publisher        : ");
        int year = console.readNonNegativeInt("Publication year : ");
        String rack = console.readLine("Rack location    : ");
        int copies = console.readPositiveInt("Copies           : ");
        bookService.addBook(title, author, isbn, category, publisher, year, rack, copies);
    }

    private static void updateBookFlow() {
        int id = console.readInt("Book ID to update: ");
        Book existing = bookService.getBookById(id);
        if (existing == null) {
            System.out.println("  Book not found.");
            return;
        }
        System.out.println("  Enter the full updated details.");
        String title = console.readLine("Title [" + existing.getTitle() + "] : ");
        String author = console.readLine("Author [" + existing.getAuthor() + "] : ");
        String isbn = console.readLine("ISBN [" + existing.getIsbn() + "] : ");
        String category = console.readLine("Category [" + existing.getCategory() + "] : ");
        String publisher = console.readLine("Publisher [" + existing.getPublisher() + "] : ");
        int year = console.readNonNegativeInt("Publication year [" + existing.getPublicationYear() + "] : ");
        String rack = console.readLine("Rack location [" + existing.getRackLocation() + "] : ");
        int copies = console.readPositiveInt("Total copies [" + existing.getTotalCopies() + "] : ");
        bookService.updateBook(id, title, author, isbn, category, publisher, year, rack, copies);
    }

    private static void studentMenu() {
        printSubMenu("STUDENT MANAGEMENT",
                "1. Register student",
                "2. View all students",
                "3. Search students",
                "4. View student details",
                "5. Update student",
                "6. Delete student",
                "7. View borrowing history");

        int choice = console.readInt("Enter choice: ");
        System.out.println();
        switch (choice) {
            case 1 -> registerStudentFlow();
            case 2 -> studentService.listAllStudents();
            case 3 -> studentService.searchStudents(console.readLine("Search name/ID/email/phone/department: "));
            case 4 -> studentService.printStudentDetails(console.readInt("Student DB ID: "));
            case 5 -> updateStudentFlow();
            case 6 -> studentService.deleteStudent(console.readInt("Student DB ID to delete: "));
            case 7 -> transactionService.listStudentHistory(console.readInt("Student DB ID: "));
            default -> System.out.println("  Invalid choice.");
        }
    }

    private static void registerStudentFlow() {
        System.out.println("  === REGISTER STUDENT ===");
        String name = console.readLine("Full Name  : ");
        String studentId = console.readLine("Student ID : ");
        String email = console.readLine("Email      : ");
        String phone = console.readLine("Phone      : ");
        String dept = console.readLine("Department : ");
        studentService.registerStudent(name, studentId, email, phone, dept);
    }

    private static void updateStudentFlow() {
        int id = console.readInt("Student DB ID to update: ");
        Student existing = studentService.getStudentById(id);
        if (existing == null) {
            System.out.println("  Student not found.");
            return;
        }
        System.out.println("  Enter the full updated details.");
        String name = console.readLine("Full Name [" + existing.getName() + "] : ");
        String studentId = console.readLine("Student ID [" + existing.getStudentId() + "] : ");
        String email = console.readLine("Email [" + existing.getEmail() + "] : ");
        String phone = console.readLine("Phone [" + existing.getPhone() + "] : ");
        String dept = console.readLine("Department [" + existing.getDepartment() + "] : ");
        boolean active = console.readYesNo("Active account");
        studentService.updateStudent(id, name, studentId, email, phone, dept, active);
    }

    private static void transactionMenu() {
        printSubMenu("TRANSACTIONS",
                "1. Issue book to student",
                "2. Return book",
                "3. Renew book",
                "4. View all active issues",
                "5. View overdue issues");

        int choice = console.readInt("Enter choice: ");
        System.out.println();
        switch (choice) {
            case 1 -> issueBookFlow();
            case 2 -> transactionService.returnBook(console.readInt("Transaction ID: "));
            case 3 -> transactionService.renewBook(console.readInt("Transaction ID: "));
            case 4 -> transactionService.listActiveIssues();
            case 5 -> transactionService.listOverdueIssues();
            default -> System.out.println("  Invalid choice.");
        }
    }

    private static void issueBookFlow() {
        System.out.println("  === ISSUE BOOK ===");
        System.out.println("  Use the View/Search menus if you need IDs.");
        int bookId = console.readInt("Book ID    : ");
        int studentId = console.readInt("Student ID : ");
        transactionService.issueBook(bookId, studentId);
    }

    private static void reportsMenu() {
        printSubMenu("REPORTS",
                "1. Dashboard summary",
                "2. Full book inventory",
                "3. All registered students",
                "4. Active issues",
                "5. Overdue issues",
                "6. Popular books",
                "7. Export CSV reports");

        int choice = console.readInt("Enter choice: ");
        System.out.println();
        switch (choice) {
            case 1 -> transactionService.printDashboard();
            case 2 -> bookService.listAllBooks();
            case 3 -> studentService.listAllStudents();
            case 4 -> transactionService.listActiveIssues();
            case 5 -> transactionService.listOverdueIssues();
            case 6 -> bookService.listPopularBooks();
            case 7 -> exportCsvReports();
            default -> System.out.println("  Invalid choice.");
        }
    }

    private static void exportCsvReports() {
        Path reportsDir = Path.of("reports");
        try {
            Files.createDirectories(reportsDir);
            Files.writeString(reportsDir.resolve("books.csv"), booksCsv());
            Files.writeString(reportsDir.resolve("students.csv"), studentsCsv());
            Files.writeString(reportsDir.resolve("active_issues.csv"), transactionsCsv(db.getActiveTransactions()));
            Files.writeString(reportsDir.resolve("overdue_issues.csv"), transactionsCsv(db.getOverdueTransactions()));
            System.out.println("  CSV reports exported to: " + reportsDir.toAbsolutePath());
        } catch (IOException e) {
            System.out.println("  Could not export reports: " + e.getMessage());
        }
    }

    private static String booksCsv() {
        StringBuilder csv = new StringBuilder("id,title,author,isbn,category,publisher,year,rack,total_copies,available_copies\n");
        for (Book b : db.getAllBooks()) {
            csv.append(b.getId()).append(',')
                    .append(csv(b.getTitle())).append(',')
                    .append(csv(b.getAuthor())).append(',')
                    .append(csv(b.getIsbn())).append(',')
                    .append(csv(b.getCategory())).append(',')
                    .append(csv(b.getPublisher())).append(',')
                    .append(b.getPublicationYear()).append(',')
                    .append(csv(b.getRackLocation())).append(',')
                    .append(b.getTotalCopies()).append(',')
                    .append(b.getAvailableCopies()).append('\n');
        }
        return csv.toString();
    }

    private static String studentsCsv() {
        StringBuilder csv = new StringBuilder("id,name,student_id,email,phone,department,active\n");
        for (Student s : db.getAllStudents()) {
            csv.append(s.getId()).append(',')
                    .append(csv(s.getName())).append(',')
                    .append(csv(s.getStudentId())).append(',')
                    .append(csv(s.getEmail())).append(',')
                    .append(csv(s.getPhone())).append(',')
                    .append(csv(s.getDepartment())).append(',')
                    .append(s.isActive()).append('\n');
        }
        return csv.toString();
    }

    private static String transactionsCsv(Iterable<Transaction> transactions) {
        StringBuilder csv = new StringBuilder("id,book_id,student_id,issue_date,due_date,return_date,status,renewals,fine\n");
        for (Transaction t : transactions) {
            csv.append(t.getId()).append(',')
                    .append(t.getBookId()).append(',')
                    .append(t.getStudentId()).append(',')
                    .append(t.getIssueDate()).append(',')
                    .append(t.getDueDate()).append(',')
                    .append(t.getReturnDate() == null ? "" : t.getReturnDate()).append(',')
                    .append(csv(t.getStatus())).append(',')
                    .append(t.getRenewals()).append(',')
                    .append(t.calculateFine()).append('\n');
        }
        return csv.toString();
    }

    private static String csv(String value) {
        if (value == null) return "";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private static void printBanner() {
        System.out.println("""

                =======================================================
                         LIBRARY MANAGEMENT SYSTEM  v2.0
                         Java + SQLite | Complete Console App
                =======================================================
                """);
    }

    private static void printMainMenu() {
        System.out.println("""

                ---------------- MAIN MENU ----------------
                1. Book Management
                2. Student Management
                3. Transactions
                4. Reports
                0. Exit
                -------------------------------------------""");
    }

    private static void printSubMenu(String title, String... items) {
        System.out.println("\n  ---- " + title + " ----");
        for (String item : items) {
            System.out.println("  " + item);
        }
        System.out.println("  " + "-".repeat(Math.max(24, title.length() + 10)));
    }
}

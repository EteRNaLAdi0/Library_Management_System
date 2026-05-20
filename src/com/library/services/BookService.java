package com.library.services;

import com.library.models.Book;
import com.library.storage.DatabaseManager;

import java.util.List;

public class BookService {

    private final DatabaseManager db;

    public BookService(DatabaseManager db) {
        this.db = db;
    }

    public boolean addBook(String title, String author, String isbn, String category, String publisher,
                           int publicationYear, String rackLocation, int copies) {
        if (title.isBlank() || author.isBlank()) {
            System.out.println("  Title and author cannot be empty.");
            return false;
        }
        if (copies < 1) {
            System.out.println("  Number of copies must be at least 1.");
            return false;
        }
        Book book = new Book(clean(title), clean(author), clean(isbn), defaultText(category, "General"),
                clean(publisher), publicationYear, clean(rackLocation), copies);
        boolean success = db.insertBook(book);
        if (success) System.out.println("  Book added successfully! [ID: " + book.getId() + "]");
        return success;
    }

    public boolean updateBook(int id, String title, String author, String isbn, String category, String publisher,
                              int publicationYear, String rackLocation, int totalCopies) {
        Book book = db.getBookById(id);
        if (book == null) {
            System.out.println("  Book not found.");
            return false;
        }
        int issuedCopies = book.getIssuedCopies();
        if (totalCopies < issuedCopies) {
            System.out.println("  Total copies cannot be less than currently issued copies (" + issuedCopies + ").");
            return false;
        }
        book.setTitle(clean(title));
        book.setAuthor(clean(author));
        book.setIsbn(clean(isbn));
        book.setCategory(defaultText(category, "General"));
        book.setPublisher(clean(publisher));
        book.setPublicationYear(publicationYear);
        book.setRackLocation(clean(rackLocation));
        book.setTotalCopies(totalCopies);
        book.setAvailableCopies(totalCopies - issuedCopies);
        boolean success = db.updateBook(book);
        if (success) System.out.println("  Book updated successfully.");
        return success;
    }

    public boolean deleteBook(int id) {
        Book book = db.getBookById(id);
        if (book == null) {
            System.out.println("  Book not found.");
            return false;
        }
        if (db.countActiveIssuesForBook(id) > 0) {
            System.out.println("  Cannot delete this book while copies are issued.");
            return false;
        }
        boolean success = db.deleteBook(id);
        if (success) System.out.println("  Book deleted successfully.");
        return success;
    }

    public void listAllBooks() {
        printBooks(db.getAllBooks(), "No books in inventory.");
    }

    public void searchBooks(String keyword) {
        List<Book> results = db.searchBooks(keyword);
        if (results.isEmpty()) {
            System.out.println("  No books found matching: \"" + keyword + "\"");
            return;
        }
        printBooks(results, "No books found.");
    }

    public void listPopularBooks() {
        printBooks(db.getPopularBooks(), "No borrowing history yet.");
    }

    public Book getBookById(int id) {
        return db.getBookById(id);
    }

    public void printBookDetails(int id) {
        Book b = db.getBookById(id);
        if (b == null) {
            System.out.println("  Book not found.");
            return;
        }
        System.out.println("  ID             : " + b.getId());
        System.out.println("  Title          : " + b.getTitle());
        System.out.println("  Author         : " + b.getAuthor());
        System.out.println("  ISBN           : " + b.getIsbn());
        System.out.println("  Category       : " + b.getCategory());
        System.out.println("  Publisher      : " + b.getPublisher());
        System.out.println("  Year           : " + (b.getPublicationYear() == 0 ? "N/A" : b.getPublicationYear()));
        System.out.println("  Rack           : " + b.getRackLocation());
        System.out.println("  Copies         : " + b.getAvailableCopies() + "/" + b.getTotalCopies());
    }

    private void printBooks(List<Book> books, String emptyMessage) {
        if (books.isEmpty()) {
            System.out.println("  " + emptyMessage);
            return;
        }
        printDivider();
        System.out.printf("  %-5s %-30s %-18s %-12s %-10s %-8s %s%n",
                "ID", "Title", "Author", "Category", "Rack", "Year", "Copies");
        printDivider();
        books.forEach(b ->
                System.out.printf("  %-5d %-30s %-18s %-12s %-10s %-8s %d/%d%n",
                        b.getId(), truncate(b.getTitle(), 28), truncate(b.getAuthor(), 16),
                        truncate(b.getCategory(), 10), truncate(b.getRackLocation(), 8),
                        b.getPublicationYear() == 0 ? "N/A" : String.valueOf(b.getPublicationYear()),
                        b.getAvailableCopies(), b.getTotalCopies())
        );
        printDivider();
        System.out.println("  Total titles: " + books.size());
    }

    private void printDivider() {
        System.out.println("  " + "-".repeat(105));
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max - 1) + "." : s;
    }

    private String clean(String s) {
        return s == null ? "" : s.trim();
    }

    private String defaultText(String value, String fallback) {
        String cleaned = clean(value);
        return cleaned.isBlank() ? fallback : cleaned;
    }
}

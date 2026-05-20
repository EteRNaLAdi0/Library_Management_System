package com.library.models;

public class Book {
    private int id;
    private String title;
    private String author;
    private String isbn;
    private String category;
    private String publisher;
    private int publicationYear;
    private String rackLocation;
    private int totalCopies;
    private int availableCopies;

    public Book(String title, String author, String isbn, int totalCopies) {
        this(title, author, isbn, "General", "", 0, "", totalCopies);
    }

    public Book(String title, String author, String isbn, String category, String publisher,
                int publicationYear, String rackLocation, int totalCopies) {
        this.title = title;
        this.author = author;
        this.isbn = isbn;
        this.category = category;
        this.publisher = publisher;
        this.publicationYear = publicationYear;
        this.rackLocation = rackLocation;
        this.totalCopies = totalCopies;
        this.availableCopies = totalCopies;
    }

    public Book(int id, String title, String author, String isbn, int totalCopies, int availableCopies) {
        this(id, title, author, isbn, "General", "", 0, "", totalCopies, availableCopies);
    }

    public Book(int id, String title, String author, String isbn, String category, String publisher,
                int publicationYear, String rackLocation, int totalCopies, int availableCopies) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.isbn = isbn;
        this.category = category;
        this.publisher = publisher;
        this.publicationYear = publicationYear;
        this.rackLocation = rackLocation;
        this.totalCopies = totalCopies;
        this.availableCopies = availableCopies;
    }

    public int getId()                  { return id; }
    public String getTitle()            { return title; }
    public String getAuthor()           { return author; }
    public String getIsbn()             { return isbn; }
    public String getCategory()         { return category; }
    public String getPublisher()        { return publisher; }
    public int getPublicationYear()     { return publicationYear; }
    public String getRackLocation()     { return rackLocation; }
    public int getTotalCopies()         { return totalCopies; }
    public int getAvailableCopies()     { return availableCopies; }

    public void setId(int id)                           { this.id = id; }
    public void setTitle(String title)                   { this.title = title; }
    public void setAuthor(String author)                 { this.author = author; }
    public void setIsbn(String isbn)                     { this.isbn = isbn; }
    public void setCategory(String category)             { this.category = category; }
    public void setPublisher(String publisher)           { this.publisher = publisher; }
    public void setPublicationYear(int publicationYear)  { this.publicationYear = publicationYear; }
    public void setRackLocation(String rackLocation)     { this.rackLocation = rackLocation; }
    public void setTotalCopies(int totalCopies)          { this.totalCopies = totalCopies; }
    public void setAvailableCopies(int availableCopies) { this.availableCopies = availableCopies; }

    public boolean isAvailable() { return availableCopies > 0; }
    public int getIssuedCopies() { return totalCopies - availableCopies; }

    @Override
    public String toString() {
        return String.format("  [ID:%-3d] %-32s | %-18s | %-12s | Rack: %-8s | Copies: %d/%d %s",
                id, title, author, category, rackLocation, availableCopies, totalCopies,
                availableCopies == 0 ? "[NOT AVAILABLE]" : "");
    }
}

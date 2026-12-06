package com.library.model;

public class Book {
    private int id;
    private String title;
    private String author;
    private String isbn;
    private String category;
    private String publisher;
    private int year;
    private int totalCopies;
    private int availableCopies;

    public Book() {}

    public int getId()                        { return id; }
    public void setId(int id)                 { this.id = id; }
    public String getTitle()                  { return title; }
    public void setTitle(String t)            { this.title = t; }
    public String getAuthor()                 { return author; }
    public void setAuthor(String a)           { this.author = a; }
    public String getIsbn()                   { return isbn; }
    public void setIsbn(String i)             { this.isbn = i; }
    public String getCategory()               { return category; }
    public void setCategory(String c)         { this.category = c; }
    public String getPublisher()              { return publisher; }
    public void setPublisher(String p)        { this.publisher = p; }
    public int getYear()                      { return year; }
    public void setYear(int y)               { this.year = y; }
    public int getTotalCopies()               { return totalCopies; }
    public void setTotalCopies(int t)         { this.totalCopies = t; }
    public int getAvailableCopies()           { return availableCopies; }
    public void setAvailableCopies(int a)     { this.availableCopies = a; }

    @Override public String toString() { return title + " by " + author; }
}

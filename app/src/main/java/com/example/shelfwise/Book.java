package com.example.shelfwise;

public final class Book {
    public final long id;
    public final String title;
    public final String author;
    public final String isbn;
    public final boolean borrowed;

    public Book(long id, String title, String author, String isbn, boolean borrowed) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.isbn = isbn;
        this.borrowed = borrowed;
    }
}

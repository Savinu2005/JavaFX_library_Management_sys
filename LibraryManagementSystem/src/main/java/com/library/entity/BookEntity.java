package com.library.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "books")
public class BookEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public int id;

    @Column(nullable = false, unique = true, length = 30)
    public String isbn;
    @Column(nullable = false, length = 180)
    public String title;
    @Column(nullable = false, length = 120)
    public String author;
    @Column(nullable = false, length = 80)
    public String category;
    @Column(name = "published_year", nullable = false)
    public int year;
    @Column(nullable = false)
    public int quantity;
    @Column(name = "available_quantity", nullable = false)
    public int available;

    protected BookEntity() {}

    public BookEntity(String isbn, String title, String author, String category, int year, int quantity) {
        this.isbn = isbn;
        this.title = title;
        this.author = author;
        this.category = category;
        this.year = year;
        this.quantity = quantity;
        this.available = quantity;
    }
}

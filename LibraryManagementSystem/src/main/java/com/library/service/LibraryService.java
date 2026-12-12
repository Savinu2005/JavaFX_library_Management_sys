package com.library.service;

import com.library.dao.LibraryDAO;
import com.library.model.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/** Business rules; controllers never access SQL or the DAO directly. */
public class LibraryService {
    private final LibraryDAO dao;

    public LibraryService() { this(new LibraryDAO()); }
    public LibraryService(LibraryDAO dao) { this.dao = dao; }

    public record Dashboard(int books, int members, int borrowed, int overdue) {}
    public Dashboard dashboard() throws Exception {
        return new Dashboard(dao.count("books"), dao.count("members"),
                dao.borrowedCount(), dao.overdueCount());
    }

    public List<Book> books() throws Exception { return dao.books(); }
    public List<Book> books(String search) throws Exception {
        String q = search == null ? "" : search.strip().toLowerCase(Locale.ROOT);
        return books().stream().filter(b -> (b.isbn + " " + b.title + " " +
                b.author + " " + b.category).toLowerCase(Locale.ROOT).contains(q)).toList();
    }
    public List<Member> members(String search) throws Exception { return dao.members(search); }
    public List<Borrowing> borrowings() throws Exception { return dao.borrowings(); }

    public void addBook(String isbn, String title, String author, String category,
                        int year, int qty) throws Exception {
        validateBook(isbn, title, author, category, year, qty);
        dao.addBook(isbn.strip(), title.strip(), author.strip(), category.strip(), year, qty);
    }
    public void updateBook(int id, String isbn, String title, String author, String category,
                           int year, int qty) throws Exception {
        validateBook(isbn, title, author, category, year, qty);
        dao.updateBook(id, isbn.strip(), title.strip(), author.strip(), category.strip(), year, qty);
    }
    public void deleteBook(int id) throws Exception { dao.deleteBook(id); }

    public void addMember(String code, String name, String email, String phone, String address) throws Exception {
        validateMember(code, name, email, phone, address);
        dao.addMember(code.strip(), name.strip(), email.strip(), phone.strip(), address.strip());
    }
    public void updateMember(int id, String code, String name, String email, String phone, String address) throws Exception {
        validateMember(code, name, email, phone, address);
        dao.updateMember(id, code.strip(), name.strip(), email.strip(), phone.strip(), address.strip());
    }
    public void deleteMember(int id) throws Exception { dao.deleteMember(id); }

    public void issue(int memberId, int bookId, LocalDate issue, LocalDate due) throws Exception {
        if (issue == null || due == null || issue.isAfter(LocalDate.now()) || due.isBefore(issue)) {
            throw new IllegalArgumentException("Issue date cannot be in the future; due date must be on or after issue date.");
        }
        dao.issue(memberId, bookId, issue, due);
    }
    public void returnBook(int borrowingId, LocalDate date) throws Exception {
        if (date == null || date.isAfter(LocalDate.now()))
            throw new IllegalArgumentException("Return date is required and cannot be in the future.");
        dao.returnBook(borrowingId, date);
    }
    private static void validateBook(String isbn, String title, String author, String category, int year, int qty) {
        required("ISBN", isbn, 30); required("Title", title, 180);
        required("Author", author, 120); required("Category", category, 80);
        if (year < 0 || year > LocalDate.now().getYear())
            throw new IllegalArgumentException("Enter a valid publication year.");
        if (qty < 1) throw new IllegalArgumentException("Quantity must be at least 1.");
    }
    private static void validateMember(String code, String name, String email, String phone, String address) {
        required("Member ID", code, 30); required("Name", name, 120);
        required("Email", email, 120); required("Phone", phone, 30); required("Address", address, 255);
        if (!email.strip().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
            throw new IllegalArgumentException("Enter a valid email address.");
        if (!phone.strip().matches("[+0-9() -]{7,30}"))
            throw new IllegalArgumentException("Enter a valid phone number.");
    }
    private static void required(String field, String value, int limit) {
        if (value == null || value.isBlank() || value.strip().length() > limit)
            throw new IllegalArgumentException(field + " is required (maximum " + limit + " characters).");
    }
}

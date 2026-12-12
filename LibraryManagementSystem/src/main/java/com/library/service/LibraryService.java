package com.library.service;

import com.library.dao.LibraryDAO;
import com.library.dto.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Business rules; controllers never access SQL or the DAO directly. */
public class LibraryService {
    private final LibraryDAO dao;

    public LibraryService() { this(new LibraryDAO()); }
    public LibraryService(LibraryDAO dao) { this.dao = dao; }

    public DashboardDTO dashboard() throws Exception {
        return new DashboardDTO(dao.count("books"), dao.count("members"),
                dao.borrowedCount(), dao.overdueCount());
    }

    public List<BookDTO> books() throws Exception {
        return dao.books().stream().map(DtoMapper::toDTO).toList();
    }
    public List<BookDTO> books(String search) throws Exception {
        String q = search == null ? "" : search.strip().toLowerCase(Locale.ROOT);
        return books().stream().filter(b -> (b.isbn() + " " + b.title() + " " +
                b.author() + " " + b.category()).toLowerCase(Locale.ROOT).contains(q)).toList();
    }
    public List<MemberDTO> members(String search) throws Exception {
        return dao.members(search).stream().map(DtoMapper::toDTO).toList();
    }
    public List<BorrowingDTO> borrowings() throws Exception {
        return dao.borrowings().stream().map(DtoMapper::toDTO).toList();
    }

    public void addBook(BookRequestDTO data) throws Exception {
        Objects.requireNonNull(data, "Book details are required.");
        validateBook(data.isbn(), data.title(), data.author(), data.category(), data.year(), data.quantity());
        dao.addBook(data.isbn().strip(), data.title().strip(), data.author().strip(),
                data.category().strip(), data.year(), data.quantity());
    }
    public void updateBook(int id, BookRequestDTO data) throws Exception {
        Objects.requireNonNull(data, "Book details are required.");
        validateBook(data.isbn(), data.title(), data.author(), data.category(), data.year(), data.quantity());
        dao.updateBook(id, data.isbn().strip(), data.title().strip(), data.author().strip(),
                data.category().strip(), data.year(), data.quantity());
    }
    public void deleteBook(int id) throws Exception { dao.deleteBook(id); }

    public void addMember(MemberRequestDTO data) throws Exception {
        Objects.requireNonNull(data, "Member details are required.");
        validateMember(data.code(), data.name(), data.email(), data.phone(), data.address());
        dao.addMember(data.code().strip(), data.name().strip(), data.email().strip(),
                data.phone().strip(), data.address().strip());
    }
    public void updateMember(int id, MemberRequestDTO data) throws Exception {
        Objects.requireNonNull(data, "Member details are required.");
        validateMember(data.code(), data.name(), data.email(), data.phone(), data.address());
        dao.updateMember(id, data.code().strip(), data.name().strip(), data.email().strip(),
                data.phone().strip(), data.address().strip());
    }
    public void deleteMember(int id) throws Exception { dao.deleteMember(id); }

    public void issue(IssueRequestDTO data) throws Exception {
        Objects.requireNonNull(data, "Issue details are required.");
        LocalDate issue = data.issueDate(), due = data.dueDate();
        if (issue == null || due == null || issue.isAfter(LocalDate.now()) || due.isBefore(issue)) {
            throw new IllegalArgumentException("Issue date cannot be in the future; due date must be on or after issue date.");
        }
        dao.issue(data.memberId(), data.bookId(), issue, due);
    }
    public void returnBook(ReturnRequestDTO data) throws Exception {
        Objects.requireNonNull(data, "Return details are required.");
        LocalDate date = data.returnDate();
        if (date == null || date.isAfter(LocalDate.now()))
            throw new IllegalArgumentException("Return date is required and cannot be in the future.");
        dao.returnBook(data.borrowingId(), date);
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

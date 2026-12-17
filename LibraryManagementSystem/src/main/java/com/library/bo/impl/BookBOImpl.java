package com.library.bo.impl;

import com.library.bo.custom.BookBO;
import com.library.dao.custom.*;
import com.library.dto.*;
import com.library.model.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class BookBOImpl implements BookBO {
    private final BookDAO dao;
    public BookBOImpl(BookDAO dao) { this.dao = Objects.requireNonNull(dao); }

    @Override public List<BookDTO> books() throws Exception {
        return dao.findAll().stream().map(DtoMapper::toDTO).toList();
    }

    @Override public List<BookDTO> books(String search) throws Exception {
        String q = search == null ? "" : search.strip().toLowerCase(Locale.ROOT);
        return books().stream().filter(b -> (b.isbn() + " " + b.title() + " " +
                b.author() + " " + b.category()).toLowerCase(Locale.ROOT).contains(q)).toList();
    }

    @Override public void addBook(BookRequestDTO data) throws Exception {
        Objects.requireNonNull(data, "Book details are required.");
        validateBook(data.isbn(), data.title(), data.author(), data.category(), data.year(), data.quantity());
        dao.save(new Book(0, data.isbn().strip(), data.title().strip(), data.author().strip(),
                data.category().strip(), data.year(), data.quantity(), data.quantity()));
    }

    @Override public void updateBook(int id, BookRequestDTO data) throws Exception {
        Objects.requireNonNull(data, "Book details are required.");
        validateBook(data.isbn(), data.title(), data.author(), data.category(), data.year(), data.quantity());
        dao.update(new Book(id, data.isbn().strip(), data.title().strip(), data.author().strip(),
                data.category().strip(), data.year(), data.quantity(), 0));
    }

    @Override public void deleteBook(int id) throws Exception { dao.deleteById(id); }

    private static void validateBook(String isbn, String title, String author, String category, int year, int qty) {
        Validation.required("ISBN", isbn, 30); Validation.required("Title", title, 180);
        Validation.required("Author", author, 120); Validation.required("Category", category, 80);
        if (year < 0 || year > LocalDate.now().getYear())
            throw new IllegalArgumentException("Enter a valid publication year.");
        if (qty < 1) throw new IllegalArgumentException("Quantity must be at least 1.");
    }
}

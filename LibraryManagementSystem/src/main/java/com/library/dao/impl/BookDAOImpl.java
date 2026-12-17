package com.library.dao.impl;

import com.library.dao.custom.BookDAO;
import com.library.entity.*;
import com.library.model.*;
import com.library.util.HibernateUtil;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.time.LocalDate;

/** Hibernate-backed catalog persistence; never exposes a managed entity. */
public final class BookDAOImpl implements BookDAO {
    @Override public List<Book> findAll() {
        return HibernateUtil.inTransaction(s -> s.createSelectionQuery(
                "from BookEntity b order by b.title", BookEntity.class).getResultList()
                .stream().map(BookDAOImpl::snapshot).toList());
    }

    @Override public void save(Book value) {
        HibernateUtil.inTransaction(s -> {
            s.persist(new BookEntity(value.isbn, value.title, value.author, value.category, value.year, value.quantity));
            return null;
        });
    }

    @Override public void update(Book value) {
        HibernateUtil.inTransaction(s -> {
            BookEntity b = s.find(BookEntity.class, value.id, LockModeType.PESSIMISTIC_WRITE);
            if (b == null) throw new IllegalArgumentException("Book not found.");
            int checkedOut = b.quantity - b.available;
            if (value.quantity < checkedOut)
                throw new IllegalArgumentException("Quantity cannot be below the number of borrowed copies.");
            b.isbn = value.isbn;
            b.title = value.title;
            b.author = value.author;
            b.category = value.category;
            b.year = value.year;
            b.available = value.quantity - checkedOut;
            b.quantity = value.quantity; // Hibernate dirty checking updates the managed entity.
            return null;
        });
    }

    @Override public void deleteById(int id) {
        HibernateUtil.inTransaction(s -> {
            BookEntity b = s.find(BookEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
            if (b == null) throw new IllegalArgumentException("Book not found.");
            long history = s.createSelectionQuery(
                    "select count(l) from BorrowingEntity l where l.book.id = :id", Long.class)
                    .setParameter("id", id).getSingleResult();
            if (history > 0) throw new IllegalArgumentException("Book has borrowing history and cannot be deleted.");
            s.remove(b);
            return null;
        });
    }

    @Override public int count() {
        return HibernateUtil.inTransaction(s -> Math.toIntExact(s.createSelectionQuery(
                "select count(e) from BookEntity e", Long.class).getSingleResult()));
    }

    @Override public Optional<Book> findById(int id) {
        return HibernateUtil.inTransaction(s -> Optional.ofNullable(s.find(BookEntity.class, id))
                .map(BookDAOImpl::snapshot));
    }
    private static Book snapshot(BookEntity b) {
        return new Book(b.id, b.isbn, b.title, b.author, b.category, b.year, b.quantity, b.available);
    }
}

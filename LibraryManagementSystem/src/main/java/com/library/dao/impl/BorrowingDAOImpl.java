package com.library.dao.impl;

import com.library.dao.custom.BorrowingDAO;
import com.library.entity.*;
import com.library.model.*;
import com.library.util.HibernateUtil;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.time.LocalDate;

/** Atomic Hibernate loan operations preserve stock and borrowing history. */
public final class BorrowingDAOImpl implements BorrowingDAO {
    @Override public List<Borrowing> findAll() {
        return HibernateUtil.inTransaction(s -> s.createSelectionQuery(
                "from BorrowingEntity l join fetch l.member join fetch l.book "
                        + "order by l.issueDate desc, l.id desc", BorrowingEntity.class).getResultList()
                .stream().map(l -> new Borrowing(l.id, l.member.id, l.book.id,
                        l.member.code, l.member.name, l.book.isbn, l.book.title,
                        l.issueDate, l.dueDate, l.returnDate, l.status.name())).toList());
    }

    @Override public int borrowedCount() {
        return HibernateUtil.inTransaction(s -> Math.toIntExact(s.createSelectionQuery(
                "select count(b) from BorrowingEntity b where b.returnDate is null", Long.class)
                .getSingleResult()));
    }

    @Override public int overdueCount() {
        return HibernateUtil.inTransaction(s -> Math.toIntExact(s.createSelectionQuery(
                "select count(b) from BorrowingEntity b where b.returnDate is null and b.dueDate < :today",
                Long.class).setParameter("today", LocalDate.now()).getSingleResult()));
    }

    @Override public void issue(int memberId, int bookId, LocalDate issue, LocalDate due) {
        if (issue == null || due == null || due.isBefore(issue))
            throw new IllegalArgumentException("Due date cannot be before issue date.");
        HibernateUtil.inTransaction(s -> {
            MemberEntity member = s.find(MemberEntity.class, memberId, LockModeType.PESSIMISTIC_WRITE);
            if (member == null) throw new IllegalArgumentException("Member not found.");
            BookEntity book = s.find(BookEntity.class, bookId, LockModeType.PESSIMISTIC_WRITE);
            if (book == null) throw new IllegalArgumentException("Book not found.");
            if (book.available < 1) throw new IllegalArgumentException("No available copies of this book.");
            s.persist(new BorrowingEntity(member, book, issue, due));
            book.available--;
            return null;
        });
    }

    @Override public void returnBook(int borrowingId, LocalDate date) {
        if (date == null) throw new IllegalArgumentException("Return date is required.");
        HibernateUtil.inTransaction(s -> {
            BorrowingEntity loan = s.find(BorrowingEntity.class, borrowingId, LockModeType.PESSIMISTIC_WRITE);
            if (loan == null) throw new IllegalArgumentException("Borrowing record not found.");
            if (loan.returnDate != null) throw new IllegalArgumentException("This book has already been returned.");
            if (date.isBefore(loan.issueDate)) throw new IllegalArgumentException("Return date cannot be before issue date.");
            int bookId = (Integer) s.getIdentifier(loan.book);
            BookEntity book = s.find(BookEntity.class, bookId, LockModeType.PESSIMISTIC_WRITE);
            if (book == null) throw new IllegalStateException("Book not found.");
            // Unwrap a possible association proxy before accessing field-mapped state.
            BookEntity managed = (BookEntity) org.hibernate.Hibernate.unproxy(book);
            if (managed.available >= managed.quantity)
                throw new IllegalStateException("Invalid stock state; return cannot be recorded.");
            managed.available++;
            loan.returnDate = date;
            loan.status = BorrowingEntity.Status.RETURNED;
            return null;
        });
    }
}

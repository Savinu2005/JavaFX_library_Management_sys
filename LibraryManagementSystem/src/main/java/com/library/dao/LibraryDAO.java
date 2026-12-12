package com.library.dao;

import com.library.entity.*;
import com.library.model.*;
import com.library.util.HibernateUtil;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;

/** Hibernate persistence operations. Models are copied while the session is open. */
public class LibraryDAO {

    public int count(String table) {
        String entity = switch (table) {
            case "books" -> "BookEntity";
            case "members" -> "MemberEntity";
            default -> throw new IllegalArgumentException("Invalid table");
        };
        return HibernateUtil.inTransaction(s -> Math.toIntExact(
                s.createSelectionQuery("select count(e) from " + entity + " e", Long.class)
                        .getSingleResult()));
    }

    public int borrowedCount() {
        return HibernateUtil.inTransaction(s -> Math.toIntExact(s.createSelectionQuery(
                "select count(b) from BorrowingEntity b where b.returnDate is null", Long.class)
                .getSingleResult()));
    }

    public int overdueCount() {
        return HibernateUtil.inTransaction(s -> Math.toIntExact(s.createSelectionQuery(
                "select count(b) from BorrowingEntity b where b.returnDate is null and b.dueDate < :today",
                Long.class).setParameter("today", LocalDate.now()).getSingleResult()));
    }

    public List<Book> books() {
        return HibernateUtil.inTransaction(s -> s.createSelectionQuery(
                "from BookEntity b order by b.title", BookEntity.class).getResultList()
                .stream().map(b -> new Book(b.id, b.isbn, b.title, b.author, b.category,
                        b.year, b.quantity, b.available)).toList());
    }

    public List<Member> members(String search) {
        String pattern = "%" + (search == null ? "" : search.toLowerCase(java.util.Locale.ROOT)) + "%";
        return HibernateUtil.inTransaction(s -> s.createSelectionQuery(
                "from MemberEntity m where lower(m.code) like :q or lower(m.name) like :q "
                        + "or lower(m.email) like :q order by m.name", MemberEntity.class)
                .setParameter("q", pattern).getResultList().stream()
                .map(m -> new Member(m.id, m.code, m.name, m.email, m.phone, m.address)).toList());
    }

    public void addBook(String isbn, String title, String author, String category, int year, int qty) {
        HibernateUtil.inTransaction(s -> {
            s.persist(new BookEntity(isbn, title, author, category, year, qty));
            return null;
        });
    }

    public void updateBook(int id, String isbn, String title, String author,
                           String category, int year, int quantity) {
        HibernateUtil.inTransaction(s -> {
            BookEntity b = s.find(BookEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
            if (b == null) throw new IllegalArgumentException("Book not found.");
            int checkedOut = b.quantity - b.available;
            if (quantity < checkedOut)
                throw new IllegalArgumentException("Quantity cannot be below the number of borrowed copies.");
            b.isbn = isbn;
            b.title = title;
            b.author = author;
            b.category = category;
            b.year = year;
            b.available = quantity - checkedOut;
            b.quantity = quantity; // Hibernate dirty checking updates the managed entity.
            return null;
        });
    }

    public void deleteBook(int id) {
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

    public void addMember(String code, String name, String email, String phone, String address) {
        HibernateUtil.inTransaction(s -> {
            s.persist(new MemberEntity(code, name, email, phone, address));
            return null;
        });
    }

    public void updateMember(int id, String code, String name, String email, String phone, String address) {
        HibernateUtil.inTransaction(s -> {
            MemberEntity m = s.find(MemberEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
            if (m == null) throw new IllegalArgumentException("Member not found.");
            m.code = code;
            m.name = name;
            m.email = email;
            m.phone = phone;
            m.address = address;
            return null;
        });
    }

    public void deleteMember(int id) {
        HibernateUtil.inTransaction(s -> {
            MemberEntity m = s.find(MemberEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
            if (m == null) throw new IllegalArgumentException("Member not found.");
            long history = s.createSelectionQuery(
                    "select count(l) from BorrowingEntity l where l.member.id = :id", Long.class)
                    .setParameter("id", id).getSingleResult();
            if (history > 0) throw new IllegalArgumentException("Member has borrowing history and cannot be deleted.");
            s.remove(m);
            return null;
        });
    }

    public List<Borrowing> borrowings() {
        return HibernateUtil.inTransaction(s -> s.createSelectionQuery(
                "from BorrowingEntity l join fetch l.member join fetch l.book "
                        + "order by l.issueDate desc, l.id desc", BorrowingEntity.class).getResultList()
                .stream().map(l -> new Borrowing(l.id, l.member.id, l.book.id,
                        l.member.code, l.member.name, l.book.isbn, l.book.title,
                        l.issueDate, l.dueDate, l.returnDate, l.status.name())).toList());
    }

    public void issue(int memberId, int bookId, LocalDate issue, LocalDate due) {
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

    public void returnBook(int borrowingId, LocalDate date) {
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

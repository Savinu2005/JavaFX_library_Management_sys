package com.library.dao.custom;
import com.library.model.Borrowing;
import java.time.LocalDate;
import java.util.List;

/** Loan mutations are atomic: loan history and available stock change together. */
public interface BorrowingDAO {
    List<Borrowing> findAll();
    int borrowedCount();
    int overdueCount();
    void issue(int memberId, int bookId, LocalDate issue, LocalDate due);
    void returnBook(int borrowingId, LocalDate date);
}

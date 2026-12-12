package com.library.dto;

import java.time.LocalDate;

/** Loan history snapshot; derived status is supplied by the service. */
public record BorrowingDTO(int id, int memberId, int bookId, String memberCode,
                           String memberName, String isbn, String title,
                           LocalDate issueDate, LocalDate dueDate, LocalDate returnDate,
                           String status, String displayStatus) {
    @Override public String toString() {
        return title + " — " + memberName + " (due " + dueDate + ")";
    }
}

package com.library.bo.impl;

import com.library.bo.custom.BorrowingBO;
import com.library.dao.custom.*;
import com.library.dto.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public final class BorrowingBOImpl implements BorrowingBO {
    private final BorrowingDAO dao;
    public BorrowingBOImpl(BorrowingDAO dao) { this.dao = Objects.requireNonNull(dao); }

    @Override public List<BorrowingDTO> borrowings() throws Exception {
        return dao.findAll().stream().map(DtoMapper::toDTO).toList();
    }

    @Override public void issue(IssueRequestDTO data) throws Exception {
        Objects.requireNonNull(data, "Issue details are required.");
        LocalDate issue = data.issueDate(), due = data.dueDate();
        if (issue == null || due == null || issue.isAfter(LocalDate.now()) || due.isBefore(issue)) {
            throw new IllegalArgumentException("Issue date cannot be in the future; due date must be on or after issue date.");
        }
        dao.issue(data.memberId(), data.bookId(), issue, due);
    }

    @Override public void returnBook(ReturnRequestDTO data) throws Exception {
        Objects.requireNonNull(data, "Return details are required.");
        LocalDate date = data.returnDate();
        if (date == null || date.isAfter(LocalDate.now()))
            throw new IllegalArgumentException("Return date is required and cannot be in the future.");
        dao.returnBook(data.borrowingId(), date);
    }
}

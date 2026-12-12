package com.library.dto;

import java.time.LocalDate;

/** Command data for issuing a book. */
public record IssueRequestDTO(int memberId, int bookId, LocalDate issueDate, LocalDate dueDate) {}

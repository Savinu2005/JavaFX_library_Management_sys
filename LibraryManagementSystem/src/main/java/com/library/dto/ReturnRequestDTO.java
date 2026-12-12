package com.library.dto;

import java.time.LocalDate;

/** Command data for recording a return. */
public record ReturnRequestDTO(int borrowingId, LocalDate returnDate) {}

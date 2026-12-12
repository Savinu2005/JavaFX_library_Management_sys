package com.library.dto;

/** Editable book attributes; available stock must not be supplied by the UI. */
public record BookRequestDTO(String isbn, String title, String author,
                             String category, int year, int quantity) {}

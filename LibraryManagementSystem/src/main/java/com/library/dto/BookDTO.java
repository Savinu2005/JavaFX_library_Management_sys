package com.library.dto;

/** Immutable catalog data transferred from the service to the view. */
public record BookDTO(int id, String isbn, String title, String author,
                      String category, int year, int quantity, int available) {
    @Override public String toString() {
        return title + " — " + isbn + " (available: " + available + ")";
    }
}

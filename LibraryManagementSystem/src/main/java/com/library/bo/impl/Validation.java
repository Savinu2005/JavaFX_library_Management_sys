package com.library.bo.impl;

final class Validation {
    private Validation() {}
    static void required(String field, String value, int limit) {
        if (value == null || value.isBlank() || value.strip().length() > limit)
            throw new IllegalArgumentException(field + " is required (maximum " + limit + " characters).");
    }
}

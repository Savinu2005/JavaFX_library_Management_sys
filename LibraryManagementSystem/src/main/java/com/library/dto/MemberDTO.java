package com.library.dto;

/** Immutable registered-member data for the presentation layer. */
public record MemberDTO(int id, String code, String name, String email,
                        String phone, String address) {
    @Override public String toString() { return name + " (" + code + ")"; }
}

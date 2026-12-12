package com.library.dto;

/** Member form values for registration and updates. */
public record MemberRequestDTO(String code, String name, String email,
                               String phone, String address) {}

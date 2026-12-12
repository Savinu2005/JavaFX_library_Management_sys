package com.library.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "librarians")
public class LibrarianEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    @Column(nullable = false, unique = true, length = 50)
    private String username;
    @Column(nullable = false, length = 100)
    private String password;
    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    protected LibrarianEntity() {}
}

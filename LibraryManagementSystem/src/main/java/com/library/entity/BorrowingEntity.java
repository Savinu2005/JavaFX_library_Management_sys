package com.library.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "borrowings")
public class BorrowingEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public int id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    public MemberEntity member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    public BookEntity book;

    @Column(name = "issue_date", nullable = false)
    public LocalDate issueDate;
    @Column(name = "due_date", nullable = false)
    public LocalDate dueDate;
    @Column(name = "return_date")
    public LocalDate returnDate;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    public Status status;

    public enum Status { BORROWED, RETURNED }

    protected BorrowingEntity() {}

    public BorrowingEntity(MemberEntity member, BookEntity book, LocalDate issueDate, LocalDate dueDate) {
        this.member = member;
        this.book = book;
        this.issueDate = issueDate;
        this.dueDate = dueDate;
        this.status = Status.BORROWED;
    }
}

package com.library.service;

import com.library.dto.BookDTO;
import com.library.dto.MemberDTO;
import com.library.dto.BorrowingDTO;
import com.library.model.Book;
import com.library.model.Member;
import com.library.model.Borrowing;

/** Maps DAO model objects into immutable presentation DTOs. */
final class DtoMapper {
    private DtoMapper() {}

    static BookDTO toDTO(Book book) {
        return new BookDTO(book.id, book.isbn, book.title, book.author,
                book.category, book.year, book.quantity, book.available);
    }

    static MemberDTO toDTO(Member member) {
        return new MemberDTO(member.id, member.code, member.name,
                member.email, member.phone, member.address);
    }

    static BorrowingDTO toDTO(Borrowing loan) {
        return new BorrowingDTO(loan.id, loan.memberId, loan.bookId, loan.memberCode,
                loan.memberName, loan.isbn, loan.title, loan.issueDate, loan.dueDate,
                loan.returnDate, loan.status, loan.displayStatus());
    }
}

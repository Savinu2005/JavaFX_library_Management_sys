package com.library.bo.impl;

import com.library.bo.custom.DashboardBO;
import com.library.dao.custom.*;
import com.library.dto.*;
import java.util.Objects;

public final class DashboardBOImpl implements DashboardBO {
    private final BookDAO books;
    private final MemberDAO members;
    private final BorrowingDAO loans;
    public DashboardBOImpl(BookDAO books, MemberDAO members, BorrowingDAO loans) {
        this.books = Objects.requireNonNull(books);
        this.members = Objects.requireNonNull(members);
        this.loans = Objects.requireNonNull(loans);
    }
    @Override public DashboardDTO dashboard() {
        return new DashboardDTO(books.count(), members.count(), loans.borrowedCount(), loans.overdueCount());
    }
}

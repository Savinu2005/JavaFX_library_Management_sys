package com.library.bo;

import com.library.bo.custom.*;
import com.library.bo.impl.*;
import com.library.dao.DAOFactory;

/** Composes business interfaces with DAO interfaces; controllers do not construct persistence classes. */
public final class BOFactory {
    private static final BOFactory INSTANCE = new BOFactory();
    private final DAOFactory dao = DAOFactory.getInstance();
    private BOFactory() {}
    public static BOFactory getInstance() { return INSTANCE; }

    public BookBO bookBO() { return new BookBOImpl(dao.bookDAO()); }
    public MemberBO memberBO() { return new MemberBOImpl(dao.memberDAO()); }
    public BorrowingBO borrowingBO() { return new BorrowingBOImpl(dao.borrowingDAO()); }
    public DashboardBO dashboardBO() { return new DashboardBOImpl(dao.bookDAO(), dao.memberDAO(), dao.borrowingDAO()); }
    public AuthBO authBO() { return new AuthBOImpl(dao.authDAO()); }
}

package com.library.dao;

import com.library.dao.custom.*;
import com.library.dao.impl.*;

/** Composition boundary: selects the Hibernate DAO implementations. */
public final class DAOFactory {
    private static final DAOFactory INSTANCE = new DAOFactory();
    private DAOFactory() {}
    public static DAOFactory getInstance() { return INSTANCE; }

    public BookDAO bookDAO() { return new BookDAOImpl(); }
    public MemberDAO memberDAO() { return new MemberDAOImpl(); }
    public BorrowingDAO borrowingDAO() { return new BorrowingDAOImpl(); }
    public AuthDAO authDAO() { return new AuthDAOImpl(); }
}

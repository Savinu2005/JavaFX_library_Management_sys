package com.library.dao;

import com.library.entity.LibrarianEntity;
import com.library.util.HibernateUtil;

public class AuthDAO {
    public boolean login(String username, String password) {
        return HibernateUtil.inTransaction(s -> s.createSelectionQuery(
                "select count(l) from LibrarianEntity l where l.username = :username and l.password = :password",
                Long.class).setParameter("username", username).setParameter("password", password)
                .getSingleResult() > 0);
    }
}

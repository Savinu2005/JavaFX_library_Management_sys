package com.library.dao.impl;

import com.library.dao.custom.AuthDAO;

import com.library.util.HibernateUtil;

public final class AuthDAOImpl implements AuthDAO {
    @Override public boolean login(String username, String password) {
        return HibernateUtil.inTransaction(s -> s.createSelectionQuery(
                "select count(l) from LibrarianEntity l where l.username = :username and l.password = :password",
                Long.class).setParameter("username", username).setParameter("password", password)
                .getSingleResult() > 0);
    }
}

package com.library.bo.impl;

import com.library.bo.custom.AuthBO;

import com.library.dao.custom.AuthDAO;
import java.util.Objects;

public final class AuthBOImpl implements AuthBO {
    private final AuthDAO dao;
    public AuthBOImpl(AuthDAO dao) { this.dao = Objects.requireNonNull(dao); }

    @Override public boolean login(String username, String password) throws Exception {
        return username != null && !username.isBlank() && password != null &&
                !password.isEmpty() && dao.login(username.strip(), password);
    }
}

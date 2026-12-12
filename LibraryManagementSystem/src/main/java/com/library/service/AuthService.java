package com.library.service;

import com.library.dao.AuthDAO;

public class AuthService {
    private final AuthDAO dao = new AuthDAO();

    public boolean login(String username, String password) throws Exception {
        return username != null && !username.isBlank() && password != null &&
                !password.isEmpty() && dao.login(username.strip(), password);
    }
}

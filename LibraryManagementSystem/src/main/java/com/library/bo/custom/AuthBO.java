package com.library.bo.custom;


public interface AuthBO {
    boolean login(String username, String password) throws Exception;
}

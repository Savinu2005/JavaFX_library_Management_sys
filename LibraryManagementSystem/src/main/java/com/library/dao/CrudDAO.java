package com.library.dao;

import java.util.List;
import java.util.Optional;

/** Shared persistence contract for editable catalog records. */
public interface CrudDAO<T> {
    List<T> findAll();
    Optional<T> findById(int id);
    void save(T record);
    void update(T record);
    void deleteById(int id);
    int count();
}

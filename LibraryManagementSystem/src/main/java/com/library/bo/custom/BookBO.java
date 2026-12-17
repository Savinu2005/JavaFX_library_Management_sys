package com.library.bo.custom;

import com.library.dto.*;
import java.util.List;

public interface BookBO {
    List<BookDTO> books() throws Exception;
    List<BookDTO> books(String search) throws Exception;
    void addBook(BookRequestDTO data) throws Exception;
    void updateBook(int id, BookRequestDTO data) throws Exception;
    void deleteBook(int id) throws Exception;
}

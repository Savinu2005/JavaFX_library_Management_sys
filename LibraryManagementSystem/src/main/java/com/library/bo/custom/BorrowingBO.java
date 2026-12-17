package com.library.bo.custom;

import com.library.dto.*;
import java.util.List;

public interface BorrowingBO {
    List<BorrowingDTO> borrowings() throws Exception;
    void issue(IssueRequestDTO data) throws Exception;
    void returnBook(ReturnRequestDTO data) throws Exception;
}

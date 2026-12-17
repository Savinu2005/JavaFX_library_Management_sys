package com.library.bo.custom;

import com.library.dto.*;
import java.util.List;

public interface MemberBO {
    List<MemberDTO> members(String search) throws Exception;
    void addMember(MemberRequestDTO data) throws Exception;
    void updateMember(int id, MemberRequestDTO data) throws Exception;
    void deleteMember(int id) throws Exception;
}

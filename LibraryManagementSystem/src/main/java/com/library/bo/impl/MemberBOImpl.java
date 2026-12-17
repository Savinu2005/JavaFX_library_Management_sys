package com.library.bo.impl;

import com.library.bo.custom.MemberBO;
import com.library.dao.custom.*;
import com.library.dto.*;
import com.library.model.*;
import java.util.List;
import java.util.Objects;

public final class MemberBOImpl implements MemberBO {
    private final MemberDAO dao;
    public MemberBOImpl(MemberDAO dao) { this.dao = Objects.requireNonNull(dao); }

    @Override public List<MemberDTO> members(String search) throws Exception {
        return dao.search(search).stream().map(DtoMapper::toDTO).toList();
    }

    @Override public void addMember(MemberRequestDTO data) throws Exception {
        Objects.requireNonNull(data, "Member details are required.");
        validateMember(data.code(), data.name(), data.email(), data.phone(), data.address());
        dao.save(new Member(0, data.code().strip(), data.name().strip(), data.email().strip(),
                data.phone().strip(), data.address().strip()));
    }

    @Override public void updateMember(int id, MemberRequestDTO data) throws Exception {
        Objects.requireNonNull(data, "Member details are required.");
        validateMember(data.code(), data.name(), data.email(), data.phone(), data.address());
        dao.update(new Member(id, data.code().strip(), data.name().strip(), data.email().strip(),
                data.phone().strip(), data.address().strip()));
    }

    @Override public void deleteMember(int id) throws Exception { dao.deleteById(id); }

    private static void validateMember(String code, String name, String email, String phone, String address) {
        Validation.required("Member ID", code, 30); Validation.required("Name", name, 120);
        Validation.required("Email", email, 120); Validation.required("Phone", phone, 30); Validation.required("Address", address, 255);
        if (!email.strip().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
            throw new IllegalArgumentException("Enter a valid email address.");
        if (!phone.strip().matches("[+0-9() -]{7,30}"))
            throw new IllegalArgumentException("Enter a valid phone number.");
    }
}

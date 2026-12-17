package com.library.dao.custom;
import com.library.dao.CrudDAO;
import com.library.model.Member;
import java.util.List;

public interface MemberDAO extends CrudDAO<Member> {
    List<Member> search(String query);
}

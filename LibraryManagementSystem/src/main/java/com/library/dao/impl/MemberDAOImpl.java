package com.library.dao.impl;

import com.library.dao.custom.MemberDAO;
import com.library.entity.*;
import com.library.model.*;
import com.library.util.HibernateUtil;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.time.LocalDate;

public final class MemberDAOImpl implements MemberDAO {
    @Override public List<Member> findAll() { return search(""); }
    @Override public List<Member> search(String search) {
        String pattern = "%" + (search == null ? "" : search.toLowerCase(java.util.Locale.ROOT)) + "%";
        return HibernateUtil.inTransaction(s -> s.createSelectionQuery(
                "from MemberEntity m where lower(m.code) like :q or lower(m.name) like :q "
                        + "or lower(m.email) like :q order by m.name", MemberEntity.class)
                .setParameter("q", pattern).getResultList().stream()
                .map(MemberDAOImpl::snapshot).toList());
    }

    @Override public void save(Member value) {
        HibernateUtil.inTransaction(s -> {
            s.persist(new MemberEntity(value.code, value.name, value.email, value.phone, value.address));
            return null;
        });
    }

    @Override public void update(Member value) {
        HibernateUtil.inTransaction(s -> {
            MemberEntity m = s.find(MemberEntity.class, value.id, LockModeType.PESSIMISTIC_WRITE);
            if (m == null) throw new IllegalArgumentException("Member not found.");
            m.code = value.code;
            m.name = value.name;
            m.email = value.email;
            m.phone = value.phone;
            m.address = value.address;
            return null;
        });
    }

    @Override public void deleteById(int id) {
        HibernateUtil.inTransaction(s -> {
            MemberEntity m = s.find(MemberEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
            if (m == null) throw new IllegalArgumentException("Member not found.");
            long history = s.createSelectionQuery(
                    "select count(l) from BorrowingEntity l where l.member.id = :id", Long.class)
                    .setParameter("id", id).getSingleResult();
            if (history > 0) throw new IllegalArgumentException("Member has borrowing history and cannot be deleted.");
            s.remove(m);
            return null;
        });
    }

    @Override public int count() {
        return HibernateUtil.inTransaction(s -> Math.toIntExact(s.createSelectionQuery(
                "select count(e) from MemberEntity e", Long.class).getSingleResult()));
    }

    @Override public Optional<Member> findById(int id) {
        return HibernateUtil.inTransaction(s -> Optional.ofNullable(s.find(MemberEntity.class, id))
                .map(MemberDAOImpl::snapshot));
    }
    private static Member snapshot(MemberEntity m) {
        return new Member(m.id, m.code, m.name, m.email, m.phone, m.address);
    }
}

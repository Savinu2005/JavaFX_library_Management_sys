package com.library.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "members")
public class MemberEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public int id;
    @Column(name = "member_code", nullable = false, unique = true, length = 30)
    public String code;
    @Column(name = "full_name", nullable = false, length = 120)
    public String name;
    @Column(nullable = false, unique = true, length = 120)
    public String email;
    @Column(nullable = false, length = 30)
    public String phone;
    @Column(nullable = false, length = 255)
    public String address;

    protected MemberEntity() {}

    public MemberEntity(String code, String name, String email, String phone, String address) {
        this.code = code;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.address = address;
    }
}

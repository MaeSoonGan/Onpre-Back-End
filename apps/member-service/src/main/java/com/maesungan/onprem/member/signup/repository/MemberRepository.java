package com.maesungan.onprem.member.signup.repository;

import com.maesungan.onprem.member.signup.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberRepository extends JpaRepository<Member, Long> {

    boolean existsByEmail(String email);

    boolean existsByLoginId(String loginId);

    boolean existsByPhone(String phone);
}

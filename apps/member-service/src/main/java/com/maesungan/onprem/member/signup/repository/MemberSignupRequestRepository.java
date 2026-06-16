package com.maesungan.onprem.member.signup.repository;

import com.maesungan.onprem.member.signup.entity.MemberSignupRequestEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberSignupRequestRepository extends JpaRepository<MemberSignupRequestEntity, Long> {

    Optional<MemberSignupRequestEntity> findByRequestId(String requestId);
}

package com.maesungan.onprem.member.signup.repository;

import com.maesungan.onprem.member.signup.entity.MemberCommandRequestEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberCommandRequestRepository extends JpaRepository<MemberCommandRequestEntity, Long> {

    Optional<MemberCommandRequestEntity> findByRequestId(String requestId);
}

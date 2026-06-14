package com.maesungan.onprem.ledger.contest.repository;

import com.maesungan.onprem.ledger.contest.entity.Contest;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContestRepository extends JpaRepository<Contest, Long> {
}

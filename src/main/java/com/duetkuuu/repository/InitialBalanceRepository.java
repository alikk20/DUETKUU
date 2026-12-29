package com.duetkuuu.repository;

import com.duetkuuu.entity.InitialBalance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface InitialBalanceRepository extends JpaRepository<InitialBalance, Long> {
    Optional<InitialBalance> findTopByOrderByIdAsc();
}

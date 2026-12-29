package com.duetkuuu.repository;

import com.duetkuuu.entity.CashDenomination;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CashDenominationRepository extends JpaRepository<CashDenomination, Long> {
    List<CashDenomination> findByInitialBalanceIdOrderByDenominationDesc(Long initialBalanceId);
}

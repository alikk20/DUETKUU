package com.duetkuuu.repository;

import com.duetkuuu.entity.EssentialFundTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EssentialFundTransactionRepository extends JpaRepository<EssentialFundTransaction, Long> {
    List<EssentialFundTransaction> findByEssentialFundIdOrderByTransactionDateDescIdDesc(Long essentialFundId);
}

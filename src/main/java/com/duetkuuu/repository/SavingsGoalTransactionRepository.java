package com.duetkuuu.repository;

import com.duetkuuu.entity.SavingsGoalTransaction;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SavingsGoalTransactionRepository extends JpaRepository<SavingsGoalTransaction, Long> {

    @EntityGraph(attributePaths = {"savingsGoal"})
    List<SavingsGoalTransaction> findBySavingsGoalIdOrderByTransactionDateDescIdDesc(Long savingsGoalId);

    @EntityGraph(attributePaths = {"savingsGoal"})
    List<SavingsGoalTransaction> findTop20ByOrderByTransactionDateDescIdDesc();

    @EntityGraph(attributePaths = {"savingsGoal"})
    List<SavingsGoalTransaction> findByTransactionId(Long transactionId);
}

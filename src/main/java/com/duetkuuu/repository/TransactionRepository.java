package com.duetkuuu.repository;

import com.duetkuuu.entity.Transaction;
import com.duetkuuu.entity.enums.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long>, JpaSpecificationExecutor<Transaction> {

    List<Transaction> findByTransactionDateBetweenOrderByTransactionDateDesc(LocalDateTime start, LocalDateTime end);

    List<Transaction> findTop10ByOrderByTransactionDateDescIdDesc();

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t " +
           "WHERE t.type = :type AND t.affectsNetReport = true " +
           "AND t.transactionDate >= :start AND t.transactionDate < :end")
    BigDecimal sumNetAmountByTypeAndDateRange(
            @Param("type") TransactionType type,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Query("SELECT COALESCE(SUM(CASE WHEN t.type = 'INCOME' THEN t.amount " +
           "WHEN t.type = 'EXPENSE' THEN -t.amount " +
           "WHEN t.type = 'ADJUSTMENT' THEN (t.cashAmount + t.saldoAmount) " +
           "ELSE 0 END), 0) " +
           "FROM Transaction t WHERE t.affectsNetReport = true " +
           "AND t.transactionDate >= :start AND t.transactionDate < :end")
    BigDecimal calculateNetChangeBetween(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);
}

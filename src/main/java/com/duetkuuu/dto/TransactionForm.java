package com.duetkuuu.dto;

import com.duetkuuu.entity.enums.FundSource;
import com.duetkuuu.entity.enums.FundTarget;
import com.duetkuuu.entity.enums.TransactionType;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class TransactionForm {

    private Long id;

    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime transactionDate = LocalDateTime.now();

    private TransactionType type = TransactionType.INCOME;
    private String category;
    private BigDecimal amount;
    private FundSource sourceFund = FundSource.CASH;
    private FundTarget targetFund = FundTarget.NONE;
    private BigDecimal cashAmount = BigDecimal.ZERO;
    private BigDecimal saldoAmount = BigDecimal.ZERO;
    private String adjustmentDirection = "ADD"; // ADD or SUBTRACT
    private String description;

    // Optional automatic allocation to a savings goal
    private Long savingsGoalId;
    private BigDecimal goalAllocationAmount = BigDecimal.ZERO;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(LocalDateTime transactionDate) {
        this.transactionDate = transactionDate;
    }

    public TransactionType getType() {
        return type;
    }

    public void setType(TransactionType type) {
        this.type = type;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public FundSource getSourceFund() {
        return sourceFund;
    }

    public void setSourceFund(FundSource sourceFund) {
        this.sourceFund = sourceFund;
    }

    public FundTarget getTargetFund() {
        return targetFund;
    }

    public void setTargetFund(FundTarget targetFund) {
        this.targetFund = targetFund;
    }

    public BigDecimal getCashAmount() {
        return cashAmount;
    }

    public void setCashAmount(BigDecimal cashAmount) {
        this.cashAmount = cashAmount;
    }

    public BigDecimal getSaldoAmount() {
        return saldoAmount;
    }

    public void setSaldoAmount(BigDecimal saldoAmount) {
        this.saldoAmount = saldoAmount;
    }

    public String getAdjustmentDirection() {
        return adjustmentDirection;
    }

    public void setAdjustmentDirection(String adjustmentDirection) {
        this.adjustmentDirection = adjustmentDirection;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getSavingsGoalId() {
        return savingsGoalId;
    }

    public void setSavingsGoalId(Long savingsGoalId) {
        this.savingsGoalId = savingsGoalId;
    }

    public BigDecimal getGoalAllocationAmount() {
        return goalAllocationAmount;
    }

    public void setGoalAllocationAmount(BigDecimal goalAllocationAmount) {
        this.goalAllocationAmount = goalAllocationAmount;
    }
}

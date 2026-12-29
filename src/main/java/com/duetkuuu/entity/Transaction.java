package com.duetkuuu.entity;

import com.duetkuuu.entity.enums.FundSource;
import com.duetkuuu.entity.enums.FundTarget;
import com.duetkuuu.entity.enums.TransactionType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "transactions",
    indexes = {
        @Index(name = "idx_transactions_date", columnList = "transaction_date"),
        @Index(name = "idx_transactions_type", columnList = "type"),
        @Index(name = "idx_transactions_category", columnList = "category")
    }
)
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_date", nullable = false)
    private LocalDateTime transactionDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private TransactionType type;

    @Column(name = "category", nullable = false, length = 50)
    private String category;

    @Column(name = "amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_fund", nullable = false, length = 20)
    private FundSource sourceFund;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_fund", nullable = false, length = 25)
    private FundTarget targetFund = FundTarget.NONE;

    @Column(name = "cash_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal cashAmount = BigDecimal.ZERO;

    @Column(name = "saldo_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal saldoAmount = BigDecimal.ZERO;

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "affects_net_report", nullable = false)
    private boolean affectsNetReport = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.transactionDate == null) {
            this.transactionDate = now;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isAffectsNetReport() {
        return affectsNetReport;
    }

    public void setAffectsNetReport(boolean affectsNetReport) {
        this.affectsNetReport = affectsNetReport;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}

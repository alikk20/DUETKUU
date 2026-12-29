package com.duetkuuu.entity;

import com.duetkuuu.entity.enums.EssentialCategory;
import com.duetkuuu.entity.enums.EssentialTransactionType;
import com.duetkuuu.entity.enums.FundSource;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "essential_fund_transactions",
    indexes = @Index(name = "idx_eft_date", columnList = "transaction_date")
)
public class EssentialFundTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "essential_fund_id", nullable = false, foreignKey = @ForeignKey(name = "fk_eft_fund"))
    private EssentialFund essentialFund;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private EssentialTransactionType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_fund", nullable = false, length = 25)
    private FundSource sourceFund;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 30)
    private EssentialCategory category;

    @Column(name = "amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "notes", length = 255)
    private String notes;

    @Column(name = "transaction_date", nullable = false)
    private LocalDateTime transactionDate;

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

    public EssentialFund getEssentialFund() {
        return essentialFund;
    }

    public void setEssentialFund(EssentialFund essentialFund) {
        this.essentialFund = essentialFund;
    }

    public EssentialTransactionType getType() {
        return type;
    }

    public void setType(EssentialTransactionType type) {
        this.type = type;
    }

    public FundSource getSourceFund() {
        return sourceFund;
    }

    public void setSourceFund(FundSource sourceFund) {
        this.sourceFund = sourceFund;
    }

    public EssentialCategory getCategory() {
        return category;
    }

    public void setCategory(EssentialCategory category) {
        this.category = category;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public LocalDateTime getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(LocalDateTime transactionDate) {
        this.transactionDate = transactionDate;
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

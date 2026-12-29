package com.duetkuuu.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "cash_denominations",
    uniqueConstraints = @UniqueConstraint(name = "uk_balance_denomination", columnNames = {"initial_balance_id", "denomination"})
)
public class CashDenomination {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "initial_balance_id", nullable = false, foreignKey = @ForeignKey(name = "fk_cash_denom_balance"))
    private InitialBalance initialBalance;

    @Column(name = "denomination", nullable = false)
    private Integer denomination;

    @Column(name = "quantity", nullable = false)
    private Integer quantity = 0;

    @Column(name = "subtotal", nullable = false, precision = 15, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.updatedAt = LocalDateTime.now();
        recalculateSubtotal();
    }

    public void recalculateSubtotal() {
        if (this.denomination != null && this.quantity != null) {
            this.subtotal = BigDecimal.valueOf(this.denomination).multiply(BigDecimal.valueOf(this.quantity));
        } else {
            this.subtotal = BigDecimal.ZERO;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public InitialBalance getInitialBalance() {
        return initialBalance;
    }

    public void setInitialBalance(InitialBalance initialBalance) {
        this.initialBalance = initialBalance;
    }

    public Integer getDenomination() {
        return denomination;
    }

    public void setDenomination(Integer denomination) {
        this.denomination = denomination;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}

package com.duetkuuu.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "initial_balance")
public class InitialBalance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "initial_cash", nullable = false, precision = 15, scale = 2)
    private BigDecimal initialCash = BigDecimal.ZERO;

    @Column(name = "initial_saldo", nullable = false, precision = 15, scale = 2)
    private BigDecimal initialSaldo = BigDecimal.ZERO;

    @Column(name = "current_cash", nullable = false, precision = 15, scale = 2)
    private BigDecimal currentCash = BigDecimal.ZERO;

    @Column(name = "current_saldo", nullable = false, precision = 15, scale = 2)
    private BigDecimal currentSaldo = BigDecimal.ZERO;

    @Column(name = "setup_at", nullable = false)
    private LocalDateTime setupAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "initialBalance", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("denomination DESC")
    private List<CashDenomination> denominations = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (this.setupAt == null) {
            this.setupAt = now;
        }
        this.updatedAt = now;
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

    public BigDecimal getInitialCash() {
        return initialCash;
    }

    public void setInitialCash(BigDecimal initialCash) {
        this.initialCash = initialCash;
    }

    public BigDecimal getInitialSaldo() {
        return initialSaldo;
    }

    public void setInitialSaldo(BigDecimal initialSaldo) {
        this.initialSaldo = initialSaldo;
    }

    public BigDecimal getCurrentCash() {
        return currentCash;
    }

    public void setCurrentCash(BigDecimal currentCash) {
        this.currentCash = currentCash;
    }

    public BigDecimal getCurrentSaldo() {
        return currentSaldo;
    }

    public void setCurrentSaldo(BigDecimal currentSaldo) {
        this.currentSaldo = currentSaldo;
    }

    public LocalDateTime getSetupAt() {
        return setupAt;
    }

    public void setSetupAt(LocalDateTime setupAt) {
        this.setupAt = setupAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<CashDenomination> getDenominations() {
        return denominations;
    }

    public void setDenominations(List<CashDenomination> denominations) {
        this.denominations = denominations;
    }
}

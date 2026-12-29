package com.duetkuuu.service;

import com.duetkuuu.dto.InitialSetupForm;
import com.duetkuuu.dto.TransactionForm;
import com.duetkuuu.entity.CashDenomination;
import com.duetkuuu.entity.InitialBalance;
import com.duetkuuu.entity.SavingsGoal;
import com.duetkuuu.entity.SavingsGoalTransaction;
import com.duetkuuu.entity.Transaction;
import com.duetkuuu.entity.enums.*;
import com.duetkuuu.repository.InitialBalanceRepository;
import com.duetkuuu.repository.SavingsGoalRepository;
import com.duetkuuu.repository.SavingsGoalTransactionRepository;
import com.duetkuuu.repository.TransactionRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class TransactionService {

    public static final List<String> EXPENSE_CATEGORIES = List.of(
            "Makan", "Bensin", "Kebutuhan kuliah", "Hiburan", "Belanja", "Kebutuhan kendaraan", "Lainnya"
    );

    public static final List<String> INCOME_CATEGORIES = List.of(
            "ShopeeFood", "Uang Saku", "Freelance / Bonus", "Lainnya"
    );

    private final TransactionRepository transactionRepository;
    private final InitialBalanceRepository initialBalanceRepository;
    private final SavingsGoalRepository savingsGoalRepository;
    private final SavingsGoalTransactionRepository savingsGoalTransactionRepository;

    public TransactionService(TransactionRepository transactionRepository,
                              InitialBalanceRepository initialBalanceRepository,
                              SavingsGoalRepository savingsGoalRepository,
                              SavingsGoalTransactionRepository savingsGoalTransactionRepository) {
        this.transactionRepository = transactionRepository;
        this.initialBalanceRepository = initialBalanceRepository;
        this.savingsGoalRepository = savingsGoalRepository;
        this.savingsGoalTransactionRepository = savingsGoalTransactionRepository;
    }

    @Transactional
    public Transaction createTransaction(TransactionForm form) {
        InitialBalance balance = getRequiredBalance();
        Transaction tx = new Transaction();
        applyFormToTransactionAndBalance(form, tx, balance);
        tx = transactionRepository.save(tx);
        initialBalanceRepository.save(balance);

        // Optional automatic allocation to Savings Goal
        allocateToSavingsGoal(form.getSavingsGoalId(), form.getGoalAllocationAmount(), tx,
                "Alokasi otomatis dari transaksi: " + (tx.getDescription() != null ? tx.getDescription() : tx.getCategory()));

        return tx;
    }

    private void allocateToSavingsGoal(Long savingsGoalId, BigDecimal allocationAmount,
                                       Transaction linkedTx, String notes) {
        if (savingsGoalId == null || allocationAmount == null || allocationAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        SavingsGoal goal = savingsGoalRepository.findById(savingsGoalId)
                .orElseThrow(() -> new IllegalArgumentException("Target tabungan tidak ditemukan."));
        goal.setCollectedAmount(goal.getCollectedAmount().add(allocationAmount));
        savingsGoalRepository.save(goal);

        SavingsGoalTransaction sgt = new SavingsGoalTransaction();
        sgt.setSavingsGoal(goal);
        sgt.setTransaction(linkedTx);
        sgt.setType(GoalTransactionType.ADD);
        sgt.setMethod(linkedTx != null ? AllocationMethod.AUTOMATIC : AllocationMethod.MANUAL);
        sgt.setAmount(allocationAmount);
        sgt.setNotes(notes);
        sgt.setTransactionDate(linkedTx != null ? linkedTx.getTransactionDate() : LocalDateTime.now());
        savingsGoalTransactionRepository.save(sgt);
    }

    @Transactional
    public Transaction updateTransaction(Long id, TransactionForm form) {
        Transaction existing = transactionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Transaksi tidak ditemukan."));
        InitialBalance balance = getRequiredBalance();

        // Reverse old effect first
        reverseBalanceEffect(existing, balance);

        // Apply new effect
        applyFormToTransactionAndBalance(form, existing, balance);
        existing = transactionRepository.save(existing);
        initialBalanceRepository.save(balance);
        return existing;
    }

    @Transactional
    public void deleteTransaction(Long id) {
        Transaction existing = transactionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Transaksi tidak ditemukan."));
        InitialBalance balance = getRequiredBalance();

        reverseBalanceEffect(existing, balance);
        if (balance.getCurrentCash().compareTo(BigDecimal.ZERO) < 0
                || balance.getCurrentSaldo().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException("Transaksi tidak dapat dihapus karena akan menyebabkan saldo negatif.");
        }

        // Reverse any linked savings goal allocations
        List<SavingsGoalTransaction> linkedAllocations = savingsGoalTransactionRepository.findByTransactionId(id);
        for (SavingsGoalTransaction sgt : linkedAllocations) {
            SavingsGoal goal = sgt.getSavingsGoal();
            if (sgt.getType() == GoalTransactionType.ADD) {
                BigDecimal updated = goal.getCollectedAmount().subtract(sgt.getAmount());
                goal.setCollectedAmount(updated.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : updated);
            } else {
                goal.setCollectedAmount(goal.getCollectedAmount().add(sgt.getAmount()));
            }
            savingsGoalRepository.save(goal);
            savingsGoalTransactionRepository.delete(sgt);
        }

        initialBalanceRepository.save(balance);
        transactionRepository.delete(existing);
    }

    /**
     * Reconciles actual counted cash denominations & saldo against current balances.
     * Automatically records INCOME (+), EXPENSE (-), TRANSFER, or ADJUSTMENT based on delta.
     */
    @Transactional
    public Transaction reconcileActualBalance(InitialSetupForm form, String description) {
        return reconcileActualBalance(form, description, null, null);
    }

    @Transactional
    public Transaction reconcileActualBalance(InitialSetupForm form, String description,
                                              Long savingsGoalId, BigDecimal goalAllocationAmount) {
        InitialBalance balance = getRequiredBalance();

        BigDecimal newCash = BigDecimal.ZERO;
        for (int denom : InitialSetupForm.DENOMINATIONS) {
            int qty = form.getQuantities() != null && form.getQuantities().get(denom) != null
                    ? Math.max(0, form.getQuantities().get(denom))
                    : 0;
            newCash = newCash.add(BigDecimal.valueOf(denom).multiply(BigDecimal.valueOf(qty)));
        }
        BigDecimal newSaldo = form.getInitialSaldo() != null ? form.getInitialSaldo() : BigDecimal.ZERO;
        if (newSaldo.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Nominal saldo tidak boleh negatif.");
        }

        BigDecimal cashDelta = newCash.subtract(balance.getCurrentCash());
        BigDecimal saldoDelta = newSaldo.subtract(balance.getCurrentSaldo());
        BigDecimal netDelta = cashDelta.add(saldoDelta);

        // Update stored denominations to reflect latest physical count
        balance.getDenominations().clear();
        initialBalanceRepository.flush();
        for (int denom : InitialSetupForm.DENOMINATIONS) {
            int qty = form.getQuantities() != null && form.getQuantities().get(denom) != null
                    ? Math.max(0, form.getQuantities().get(denom))
                    : 0;
            CashDenomination cd = new CashDenomination();
            cd.setInitialBalance(balance);
            cd.setDenomination(denom);
            cd.setQuantity(qty);
            cd.recalculateSubtotal();
            balance.getDenominations().add(cd);
        }

        if (cashDelta.compareTo(BigDecimal.ZERO) == 0 && saldoDelta.compareTo(BigDecimal.ZERO) == 0) {
            initialBalanceRepository.save(balance);
            allocateToSavingsGoal(savingsGoalId, goalAllocationAmount, null,
                    hasText(description) ? description.trim() : "Alokasi saat hitung ulang keuangan");
            return null;
        }

        balance.setCurrentCash(newCash);
        balance.setCurrentSaldo(newSaldo);
        initialBalanceRepository.save(balance);

        Transaction tx = new Transaction();
        tx.setTransactionDate(LocalDateTime.now());
        tx.setDescription(hasText(description) ? description.trim() : "Hitung ulang keuangan aktual");

        if (netDelta.compareTo(BigDecimal.ZERO) == 0) {
            // Pure transfer between Cash and Saldo
            tx.setType(TransactionType.TRANSFER);
            tx.setCategory("Transfer Internal");
            tx.setAmount(cashDelta.abs());
            tx.setSourceFund(cashDelta.compareTo(BigDecimal.ZERO) < 0 ? FundSource.CASH : FundSource.SALDO);
            tx.setTargetFund(cashDelta.compareTo(BigDecimal.ZERO) < 0 ? FundTarget.SALDO : FundTarget.CASH);
            tx.setCashAmount(cashDelta.abs());
            tx.setSaldoAmount(saldoDelta.abs());
            tx.setAffectsNetReport(false);
        } else if (netDelta.compareTo(BigDecimal.ZERO) > 0
                && cashDelta.compareTo(BigDecimal.ZERO) >= 0
                && saldoDelta.compareTo(BigDecimal.ZERO) >= 0) {
            tx.setType(TransactionType.INCOME);
            tx.setCategory("Hitung Ulang (Pendapatan)");
            tx.setAmount(netDelta);
            tx.setSourceFund(resolveSource(cashDelta, saldoDelta));
            tx.setTargetFund(FundTarget.NONE);
            tx.setCashAmount(cashDelta);
            tx.setSaldoAmount(saldoDelta);
            tx.setAffectsNetReport(true);
        } else if (netDelta.compareTo(BigDecimal.ZERO) < 0
                && cashDelta.compareTo(BigDecimal.ZERO) <= 0
                && saldoDelta.compareTo(BigDecimal.ZERO) <= 0) {
            tx.setType(TransactionType.EXPENSE);
            tx.setCategory("Hitung Ulang (Pengeluaran)");
            tx.setAmount(netDelta.abs());
            tx.setSourceFund(resolveSource(cashDelta.abs(), saldoDelta.abs()));
            tx.setTargetFund(FundTarget.NONE);
            tx.setCashAmount(cashDelta.abs());
            tx.setSaldoAmount(saldoDelta.abs());
            tx.setAffectsNetReport(true);
        } else {
            tx.setType(TransactionType.ADJUSTMENT);
            tx.setCategory("Hitung Ulang Keuangan");
            tx.setAmount(netDelta.abs());
            tx.setSourceFund(FundSource.SPLIT);
            tx.setTargetFund(FundTarget.NONE);
            tx.setCashAmount(cashDelta);
            tx.setSaldoAmount(saldoDelta);
            tx.setAffectsNetReport(true);
        }

        Transaction saved = transactionRepository.save(tx);
        allocateToSavingsGoal(savingsGoalId, goalAllocationAmount, saved,
                "Alokasi otomatis dari hitung ulang: " + saved.getDescription());
        return saved;
    }

    private FundSource resolveSource(BigDecimal cashPart, BigDecimal saldoPart) {
        boolean hasCash = cashPart.compareTo(BigDecimal.ZERO) > 0;
        boolean hasSaldo = saldoPart.compareTo(BigDecimal.ZERO) > 0;
        if (hasCash && hasSaldo) return FundSource.SPLIT;
        return hasCash ? FundSource.CASH : FundSource.SALDO;
    }

    @Transactional(readOnly = true)
    public Transaction getById(Long id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Transaksi tidak ditemukan."));
    }

    @Transactional(readOnly = true)
    public TransactionForm toForm(Transaction tx) {
        TransactionForm form = new TransactionForm();
        form.setId(tx.getId());
        form.setTransactionDate(tx.getTransactionDate());
        form.setType(tx.getType());
        form.setCategory(tx.getCategory());
        form.setAmount(tx.getAmount());
        form.setSourceFund(tx.getSourceFund());
        form.setTargetFund(tx.getTargetFund());
        form.setCashAmount(tx.getCashAmount().abs());
        form.setSaldoAmount(tx.getSaldoAmount().abs());
        form.setDescription(tx.getDescription());
        if (tx.getType() == TransactionType.ADJUSTMENT) {
            BigDecimal net = tx.getCashAmount().add(tx.getSaldoAmount());
            form.setAdjustmentDirection(net.compareTo(BigDecimal.ZERO) < 0 ? "SUBTRACT" : "ADD");
        }
        return form;
    }

    @Transactional(readOnly = true)
    public Page<Transaction> searchTransactions(LocalDate startDate,
                                                LocalDate endDate,
                                                TransactionType type,
                                                String category,
                                                String keyword,
                                                Pageable pageable) {
        Specification<Transaction> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("transactionDate"), startDate.atStartOfDay()));
            }
            if (endDate != null) {
                predicates.add(cb.lessThan(root.get("transactionDate"), endDate.plusDays(1).atStartOfDay()));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (category != null && !category.isBlank()) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("description")), pattern),
                        cb.like(cb.lower(root.get("category")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return transactionRepository.findAll(spec, pageable);
    }

    private void applyFormToTransactionAndBalance(TransactionForm form, Transaction tx, InitialBalance balance) {
        if (form.getAmount() == null || form.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Nominal transaksi harus lebih dari nol.");
        }

        BigDecimal amount = form.getAmount();
        tx.setTransactionDate(form.getTransactionDate() != null ? form.getTransactionDate() : LocalDateTime.now());
        tx.setType(form.getType());
        tx.setAmount(amount);
        tx.setDescription(form.getDescription());

        switch (form.getType()) {
            case INCOME -> handleIncome(form, tx, balance, amount);
            case EXPENSE -> handleExpense(form, tx, balance, amount);
            case TRANSFER -> handleTransfer(form, tx, balance, amount);
            case ADJUSTMENT -> handleAdjustment(form, tx, balance, amount);
        }
    }

    private void handleIncome(TransactionForm form, Transaction tx, InitialBalance balance, BigDecimal amount) {
        tx.setCategory(hasText(form.getCategory()) ? form.getCategory() : "ShopeeFood");
        tx.setTargetFund(FundTarget.NONE);
        tx.setAffectsNetReport(true);

        FundSource source = form.getSourceFund() != null ? form.getSourceFund() : FundSource.CASH;
        tx.setSourceFund(source);

        if (source == FundSource.CASH) {
            tx.setCashAmount(amount);
            tx.setSaldoAmount(BigDecimal.ZERO);
            balance.setCurrentCash(balance.getCurrentCash().add(amount));
        } else if (source == FundSource.SALDO) {
            tx.setCashAmount(BigDecimal.ZERO);
            tx.setSaldoAmount(amount);
            balance.setCurrentSaldo(balance.getCurrentSaldo().add(amount));
        } else if (source == FundSource.SPLIT) {
            BigDecimal cashPart = form.getCashAmount() != null ? form.getCashAmount() : BigDecimal.ZERO;
            BigDecimal saldoPart = form.getSaldoAmount() != null ? form.getSaldoAmount() : BigDecimal.ZERO;
            if (cashPart.compareTo(BigDecimal.ZERO) < 0 || saldoPart.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Pembagian Cash dan Saldo tidak boleh negatif.");
            }
            if (cashPart.add(saldoPart).compareTo(amount) != 0) {
                throw new IllegalArgumentException("Jumlah pembagian Cash dan Saldo harus sama dengan total pemasukan.");
            }
            tx.setCashAmount(cashPart);
            tx.setSaldoAmount(saldoPart);
            balance.setCurrentCash(balance.getCurrentCash().add(cashPart));
            balance.setCurrentSaldo(balance.getCurrentSaldo().add(saldoPart));
        } else {
            throw new IllegalArgumentException("Sumber dana pemasukan tidak valid.");
        }
    }

    private void handleExpense(TransactionForm form, Transaction tx, InitialBalance balance, BigDecimal amount) {
        tx.setCategory(hasText(form.getCategory()) ? form.getCategory() : "Lainnya");
        tx.setTargetFund(FundTarget.NONE);
        tx.setAffectsNetReport(true);

        FundSource source = form.getSourceFund();
        if (source == FundSource.CASH) {
            if (balance.getCurrentCash().compareTo(amount) < 0) {
                throw new IllegalArgumentException("Dana Cash tidak mencukupi untuk pengeluaran ini.");
            }
            tx.setSourceFund(FundSource.CASH);
            tx.setCashAmount(amount);
            tx.setSaldoAmount(BigDecimal.ZERO);
            balance.setCurrentCash(balance.getCurrentCash().subtract(amount));
        } else if (source == FundSource.SALDO) {
            if (balance.getCurrentSaldo().compareTo(amount) < 0) {
                throw new IllegalArgumentException("Dana Saldo tidak mencukupi untuk pengeluaran ini.");
            }
            tx.setSourceFund(FundSource.SALDO);
            tx.setCashAmount(BigDecimal.ZERO);
            tx.setSaldoAmount(amount);
            balance.setCurrentSaldo(balance.getCurrentSaldo().subtract(amount));
        } else {
            throw new IllegalArgumentException("Sumber dana pengeluaran harus Cash atau Saldo.");
        }
    }

    private void handleTransfer(TransactionForm form, Transaction tx, InitialBalance balance, BigDecimal amount) {
        tx.setCategory("Transfer Internal");
        tx.setAffectsNetReport(false);

        FundSource source = form.getSourceFund();
        if (source == FundSource.CASH) {
            if (balance.getCurrentCash().compareTo(amount) < 0) {
                throw new IllegalArgumentException("Dana Cash tidak mencukupi untuk transfer.");
            }
            tx.setSourceFund(FundSource.CASH);
            tx.setTargetFund(FundTarget.SALDO);
            tx.setCashAmount(amount);
            tx.setSaldoAmount(amount);
            balance.setCurrentCash(balance.getCurrentCash().subtract(amount));
            balance.setCurrentSaldo(balance.getCurrentSaldo().add(amount));
        } else if (source == FundSource.SALDO) {
            if (balance.getCurrentSaldo().compareTo(amount) < 0) {
                throw new IllegalArgumentException("Dana Saldo tidak mencukupi untuk transfer.");
            }
            tx.setSourceFund(FundSource.SALDO);
            tx.setTargetFund(FundTarget.CASH);
            tx.setCashAmount(amount);
            tx.setSaldoAmount(amount);
            balance.setCurrentSaldo(balance.getCurrentSaldo().subtract(amount));
            balance.setCurrentCash(balance.getCurrentCash().add(amount));
        } else {
            throw new IllegalArgumentException("Transfer hanya dapat dilakukan antara Cash dan Saldo.");
        }
    }

    private void handleAdjustment(TransactionForm form, Transaction tx, InitialBalance balance, BigDecimal amount) {
        tx.setCategory("Penyesuaian Saldo");
        tx.setTargetFund(FundTarget.NONE);
        tx.setAffectsNetReport(true);

        boolean isSubtract = "SUBTRACT".equalsIgnoreCase(form.getAdjustmentDirection());
        BigDecimal signedDelta = isSubtract ? amount.negate() : amount;

        FundSource source = form.getSourceFund();
        if (source == FundSource.CASH) {
            BigDecimal updated = balance.getCurrentCash().add(signedDelta);
            if (updated.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Penyesuaian menyebabkan Cash menjadi negatif.");
            }
            tx.setSourceFund(FundSource.CASH);
            tx.setCashAmount(signedDelta);
            tx.setSaldoAmount(BigDecimal.ZERO);
            balance.setCurrentCash(updated);
        } else if (source == FundSource.SALDO) {
            BigDecimal updated = balance.getCurrentSaldo().add(signedDelta);
            if (updated.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Penyesuaian menyebabkan Saldo menjadi negatif.");
            }
            tx.setSourceFund(FundSource.SALDO);
            tx.setCashAmount(BigDecimal.ZERO);
            tx.setSaldoAmount(signedDelta);
            balance.setCurrentSaldo(updated);
        } else {
            throw new IllegalArgumentException("Sumber dana penyesuaian harus Cash atau Saldo.");
        }
    }

    private void reverseBalanceEffect(Transaction tx, InitialBalance balance) {
        switch (tx.getType()) {
            case INCOME -> {
                balance.setCurrentCash(balance.getCurrentCash().subtract(tx.getCashAmount()));
                balance.setCurrentSaldo(balance.getCurrentSaldo().subtract(tx.getSaldoAmount()));
            }
            case EXPENSE -> {
                balance.setCurrentCash(balance.getCurrentCash().add(tx.getCashAmount()));
                balance.setCurrentSaldo(balance.getCurrentSaldo().add(tx.getSaldoAmount()));
            }
            case TRANSFER -> {
                if (tx.getSourceFund() == FundSource.CASH && tx.getTargetFund() == FundTarget.SALDO) {
                    balance.setCurrentCash(balance.getCurrentCash().add(tx.getAmount()));
                    balance.setCurrentSaldo(balance.getCurrentSaldo().subtract(tx.getAmount()));
                } else if (tx.getSourceFund() == FundSource.SALDO && tx.getTargetFund() == FundTarget.CASH) {
                    balance.setCurrentSaldo(balance.getCurrentSaldo().add(tx.getAmount()));
                    balance.setCurrentCash(balance.getCurrentCash().subtract(tx.getAmount()));
                }
            }
            case ADJUSTMENT -> {
                balance.setCurrentCash(balance.getCurrentCash().subtract(tx.getCashAmount()));
                balance.setCurrentSaldo(balance.getCurrentSaldo().subtract(tx.getSaldoAmount()));
            }
        }
    }

    private InitialBalance getRequiredBalance() {
        return initialBalanceRepository.findTopByOrderByIdAsc()
                .orElseThrow(() -> new IllegalStateException("Silakan selesaikan pengaturan awal terlebih dahulu."));
    }

    private boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}

package com.duetkuuu.service;

import com.duetkuuu.entity.EssentialFund;
import com.duetkuuu.entity.EssentialFundTransaction;
import com.duetkuuu.entity.InitialBalance;
import com.duetkuuu.entity.enums.EssentialCategory;
import com.duetkuuu.entity.enums.EssentialTransactionType;
import com.duetkuuu.entity.enums.FundSource;
import com.duetkuuu.repository.EssentialFundRepository;
import com.duetkuuu.repository.EssentialFundTransactionRepository;
import com.duetkuuu.repository.InitialBalanceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class EssentialFundService {

    private final EssentialFundRepository essentialFundRepository;
    private final EssentialFundTransactionRepository essentialFundTransactionRepository;
    private final InitialBalanceRepository initialBalanceRepository;

    public EssentialFundService(EssentialFundRepository essentialFundRepository,
                                EssentialFundTransactionRepository essentialFundTransactionRepository,
                                InitialBalanceRepository initialBalanceRepository) {
        this.essentialFundRepository = essentialFundRepository;
        this.essentialFundTransactionRepository = essentialFundTransactionRepository;
        this.initialBalanceRepository = initialBalanceRepository;
    }

    @Transactional(readOnly = true)
    public EssentialFund getFund() {
        return essentialFundRepository.findTopByOrderByIdAsc()
                .orElseThrow(() -> new IllegalStateException("Dana Kebutuhan Pokok belum diinisialisasi."));
    }

    @Transactional(readOnly = true)
    public List<EssentialFundTransaction> getHistory() {
        EssentialFund fund = getFund();
        return essentialFundTransactionRepository.findByEssentialFundIdOrderByTransactionDateDescIdDesc(fund.getId());
    }

    @Transactional
    public void allocate(FundSource sourceFund, BigDecimal amount, String notes, LocalDateTime date) {
        validatePositive(amount);
        if (sourceFund != FundSource.CASH && sourceFund != FundSource.SALDO) {
            throw new IllegalArgumentException("Sumber penyisihan harus Cash atau Saldo.");
        }

        EssentialFund fund = getFund();
        InitialBalance balance = getRequiredBalance();

        deductFromPrimary(balance, sourceFund, amount);
        fund.setCurrentAmount(fund.getCurrentAmount().add(amount));

        initialBalanceRepository.save(balance);
        essentialFundRepository.save(fund);

        EssentialFundTransaction tx = new EssentialFundTransaction();
        tx.setEssentialFund(fund);
        tx.setType(EssentialTransactionType.ALLOCATE);
        tx.setSourceFund(sourceFund);
        tx.setCategory(EssentialCategory.PENYISIHAN);
        tx.setAmount(amount);
        tx.setNotes(notes);
        tx.setTransactionDate(date != null ? date : LocalDateTime.now());
        essentialFundTransactionRepository.save(tx);
    }

    @Transactional
    public void useFund(EssentialCategory category, BigDecimal amount, String notes, LocalDateTime date) {
        validatePositive(amount);
        if (category == null || category == EssentialCategory.PENYISIHAN) {
            throw new IllegalArgumentException("Pilih kategori penggunaan (Oli Mesin, Oli Gardan, atau Kuota Internet).");
        }

        EssentialFund fund = getFund();
        if (fund.getCurrentAmount().compareTo(amount) < 0) {
            throw new IllegalArgumentException("Dana Kebutuhan Pokok tidak mencukupi.");
        }

        fund.setCurrentAmount(fund.getCurrentAmount().subtract(amount));
        essentialFundRepository.save(fund);

        EssentialFundTransaction tx = new EssentialFundTransaction();
        tx.setEssentialFund(fund);
        tx.setType(EssentialTransactionType.USE);
        tx.setSourceFund(FundSource.ESSENTIAL_FUND);
        tx.setCategory(category);
        tx.setAmount(amount);
        tx.setNotes(notes);
        tx.setTransactionDate(date != null ? date : LocalDateTime.now());
        essentialFundTransactionRepository.save(tx);
    }

    @Transactional
    public void updateTransaction(Long txId, FundSource newSourceFund, EssentialCategory newCategory,
                                  BigDecimal newAmount, String newNotes) {
        validatePositive(newAmount);
        EssentialFundTransaction existing = essentialFundTransactionRepository.findById(txId)
                .orElseThrow(() -> new IllegalArgumentException("Riwayat transaksi kebutuhan pokok tidak ditemukan."));
        EssentialFund fund = existing.getEssentialFund();

        if (existing.getType() == EssentialTransactionType.ALLOCATE) {
            if (newSourceFund != FundSource.CASH && newSourceFund != FundSource.SALDO) {
                throw new IllegalArgumentException("Sumber penyisihan harus Cash atau Saldo.");
            }
            InitialBalance balance = getRequiredBalance();
            // Reverse old allocation
            addToPrimary(balance, existing.getSourceFund(), existing.getAmount());
            fund.setCurrentAmount(fund.getCurrentAmount().subtract(existing.getAmount()));

            // Apply new allocation
            deductFromPrimary(balance, newSourceFund, newAmount);
            fund.setCurrentAmount(fund.getCurrentAmount().add(newAmount));
            if (fund.getCurrentAmount().compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalStateException("Perubahan menyebabkan Dana Kebutuhan Pokok negatif.");
            }

            existing.setSourceFund(newSourceFund);
            existing.setAmount(newAmount);
            existing.setNotes(newNotes);
            initialBalanceRepository.save(balance);
        } else {
            if (newCategory == null || newCategory == EssentialCategory.PENYISIHAN) {
                throw new IllegalArgumentException("Kategori penggunaan tidak valid.");
            }
            // Reverse old usage
            fund.setCurrentAmount(fund.getCurrentAmount().add(existing.getAmount()));
            // Apply new usage
            if (fund.getCurrentAmount().compareTo(newAmount) < 0) {
                throw new IllegalArgumentException("Dana Kebutuhan Pokok tidak mencukupi untuk perubahan ini.");
            }
            fund.setCurrentAmount(fund.getCurrentAmount().subtract(newAmount));

            existing.setCategory(newCategory);
            existing.setAmount(newAmount);
            existing.setNotes(newNotes);
        }

        essentialFundRepository.save(fund);
        essentialFundTransactionRepository.save(existing);
    }

    private void deductFromPrimary(InitialBalance balance, FundSource source, BigDecimal amount) {
        if (source == FundSource.CASH) {
            if (balance.getCurrentCash().compareTo(amount) < 0) {
                throw new IllegalArgumentException("Dana Cash tidak mencukupi.");
            }
            balance.setCurrentCash(balance.getCurrentCash().subtract(amount));
        } else {
            if (balance.getCurrentSaldo().compareTo(amount) < 0) {
                throw new IllegalArgumentException("Dana Saldo tidak mencukupi.");
            }
            balance.setCurrentSaldo(balance.getCurrentSaldo().subtract(amount));
        }
    }

    private void addToPrimary(InitialBalance balance, FundSource source, BigDecimal amount) {
        if (source == FundSource.CASH) {
            balance.setCurrentCash(balance.getCurrentCash().add(amount));
        } else if (source == FundSource.SALDO) {
            balance.setCurrentSaldo(balance.getCurrentSaldo().add(amount));
        }
    }

    private InitialBalance getRequiredBalance() {
        return initialBalanceRepository.findTopByOrderByIdAsc()
                .orElseThrow(() -> new IllegalStateException("Silakan selesaikan pengaturan awal terlebih dahulu."));
    }

    private void validatePositive(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Nominal harus lebih dari nol.");
        }
    }
}

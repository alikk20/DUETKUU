package com.duetkuuu.service;

import com.duetkuuu.dto.InitialSetupForm;
import com.duetkuuu.entity.AppSettings;
import com.duetkuuu.entity.CashDenomination;
import com.duetkuuu.entity.InitialBalance;
import com.duetkuuu.repository.AppSettingsRepository;
import com.duetkuuu.repository.CashDenominationRepository;
import com.duetkuuu.repository.InitialBalanceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Service
public class SetupService {

    private final AppSettingsRepository appSettingsRepository;
    private final InitialBalanceRepository initialBalanceRepository;
    private final CashDenominationRepository cashDenominationRepository;

    public SetupService(AppSettingsRepository appSettingsRepository,
                        InitialBalanceRepository initialBalanceRepository,
                        CashDenominationRepository cashDenominationRepository) {
        this.appSettingsRepository = appSettingsRepository;
        this.initialBalanceRepository = initialBalanceRepository;
        this.cashDenominationRepository = cashDenominationRepository;
    }

    @Transactional
    public void completeInitialSetup(InitialSetupForm form) {
        BigDecimal initialSaldo = sanitizeAmount(form.getInitialSaldo());
        BigDecimal initialCash = calculateTotalCash(form.getQuantities());

        InitialBalance balance = initialBalanceRepository.findTopByOrderByIdAsc()
                .orElseGet(InitialBalance::new);

        balance.setInitialCash(initialCash);
        balance.setInitialSaldo(initialSaldo);
        balance.setCurrentCash(initialCash);
        balance.setCurrentSaldo(initialSaldo);
        balance.setSetupAt(LocalDateTime.now());
        balance = initialBalanceRepository.save(balance);

        saveDenominations(balance, form.getQuantities());

        AppSettings settings = appSettingsRepository.findTopByOrderByIdAsc()
                .orElseGet(AppSettings::new);
        settings.setInitialSetupCompleted(true);
        appSettingsRepository.saveAndFlush(settings);
    }

    /**
     * Adjusts initial cash & saldo from Settings without deleting transaction history.
     * Applies the delta between new initial values and old initial values to current balances.
     */
    @Transactional
    public void adjustInitialBalance(InitialSetupForm form) {
        BigDecimal newInitialSaldo = sanitizeAmount(form.getInitialSaldo());
        BigDecimal newInitialCash = calculateTotalCash(form.getQuantities());

        InitialBalance balance = initialBalanceRepository.findTopByOrderByIdAsc()
                .orElseThrow(() -> new IllegalStateException("Initial setup belum dilakukan."));

        BigDecimal cashDelta = newInitialCash.subtract(balance.getInitialCash());
        BigDecimal saldoDelta = newInitialSaldo.subtract(balance.getInitialSaldo());

        BigDecimal updatedCurrentCash = balance.getCurrentCash().add(cashDelta);
        BigDecimal updatedCurrentSaldo = balance.getCurrentSaldo().add(saldoDelta);

        if (updatedCurrentCash.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Penyesuaian menyebabkan Cash saat ini menjadi negatif.");
        }
        if (updatedCurrentSaldo.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Penyesuaian menyebabkan Saldo saat ini menjadi negatif.");
        }

        balance.setInitialCash(newInitialCash);
        balance.setInitialSaldo(newInitialSaldo);
        balance.setCurrentCash(updatedCurrentCash);
        balance.setCurrentSaldo(updatedCurrentSaldo);
        balance = initialBalanceRepository.save(balance);

        saveDenominations(balance, form.getQuantities());
    }

    public InitialSetupForm getCurrentInitialForm() {
        InitialSetupForm form = new InitialSetupForm();
        initialBalanceRepository.findTopByOrderByIdAsc().ifPresent(balance -> {
            form.setInitialSaldo(balance.getInitialSaldo());
            cashDenominationRepository.findByInitialBalanceIdOrderByDenominationDesc(balance.getId())
                    .forEach(d -> form.getQuantities().put(d.getDenomination(), d.getQuantity()));
        });
        return form;
    }

    private void saveDenominations(InitialBalance balance, Map<Integer, Integer> quantities) {
        balance.getDenominations().clear();
        initialBalanceRepository.flush();

        for (int denom : InitialSetupForm.DENOMINATIONS) {
            int qty = quantities != null && quantities.get(denom) != null
                    ? Math.max(0, quantities.get(denom))
                    : 0;
            CashDenomination cd = new CashDenomination();
            cd.setInitialBalance(balance);
            cd.setDenomination(denom);
            cd.setQuantity(qty);
            cd.recalculateSubtotal();
            balance.getDenominations().add(cd);
        }
        initialBalanceRepository.save(balance);
    }

    private BigDecimal calculateTotalCash(Map<Integer, Integer> quantities) {
        BigDecimal total = BigDecimal.ZERO;
        for (int denom : InitialSetupForm.DENOMINATIONS) {
            int qty = quantities != null && quantities.get(denom) != null
                    ? Math.max(0, quantities.get(denom))
                    : 0;
            total = total.add(BigDecimal.valueOf(denom).multiply(BigDecimal.valueOf(qty)));
        }
        return total;
    }

    private BigDecimal sanitizeAmount(BigDecimal value) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Nominal saldo awal tidak boleh negatif.");
        }
        return value;
    }
}

package com.duetkuuu.service;

import com.duetkuuu.dto.ChartDataDto;
import com.duetkuuu.dto.DashboardSummaryDto;
import com.duetkuuu.entity.*;
import com.duetkuuu.entity.enums.TransactionType;
import com.duetkuuu.entity.enums.WishlistStatus;
import com.duetkuuu.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final AppSettingsRepository appSettingsRepository;
    private final InitialBalanceRepository initialBalanceRepository;
    private final CashDenominationRepository cashDenominationRepository;
    private final TransactionRepository transactionRepository;
    private final SavingsGoalRepository savingsGoalRepository;
    private final WishlistRepository wishlistRepository;
    private final EssentialFundRepository essentialFundRepository;

    public DashboardService(AppSettingsRepository appSettingsRepository,
                            InitialBalanceRepository initialBalanceRepository,
                            CashDenominationRepository cashDenominationRepository,
                            TransactionRepository transactionRepository,
                            SavingsGoalRepository savingsGoalRepository,
                            WishlistRepository wishlistRepository,
                            EssentialFundRepository essentialFundRepository) {
        this.appSettingsRepository = appSettingsRepository;
        this.initialBalanceRepository = initialBalanceRepository;
        this.cashDenominationRepository = cashDenominationRepository;
        this.transactionRepository = transactionRepository;
        this.savingsGoalRepository = savingsGoalRepository;
        this.wishlistRepository = wishlistRepository;
        this.essentialFundRepository = essentialFundRepository;
    }

    public DashboardSummaryDto getSummary() {
        DashboardSummaryDto dto = new DashboardSummaryDto();

        boolean setupDone = appSettingsRepository.findTopByOrderByIdAsc()
                .map(AppSettings::isInitialSetupCompleted)
                .orElse(false);
        dto.setInitialSetupCompleted(setupDone);

        InitialBalance balance = initialBalanceRepository.findTopByOrderByIdAsc().orElse(null);
        BigDecimal cash = balance != null ? balance.getCurrentCash() : BigDecimal.ZERO;
        BigDecimal saldo = balance != null ? balance.getCurrentSaldo() : BigDecimal.ZERO;
        BigDecimal primaryTotal = cash.add(saldo);

        dto.setCashBalance(cash);
        dto.setSaldoBalance(saldo);
        dto.setTotalPrimaryFinance(primaryTotal);

        if (balance != null) {
            dto.setInitialDenominations(
                    cashDenominationRepository.findByInitialBalanceIdOrderByDenominationDesc(balance.getId())
            );
        }

        EssentialFund essentialFund = essentialFundRepository.findTopByOrderByIdAsc().orElse(null);
        BigDecimal essentialBalance = essentialFund != null ? essentialFund.getCurrentAmount() : BigDecimal.ZERO;
        dto.setEssentialFund(essentialFund);
        dto.setEssentialFundBalance(essentialBalance);
        dto.setEssentialProgressPercentage(essentialFund != null ? essentialFund.getProgressPercentage() : 0);

        dto.setTotalAssets(primaryTotal.add(essentialBalance));

        // Daily net change: today's net change (income - expense + adjustments)
        LocalDate today = LocalDate.now();
        LocalDateTime startOfToday = today.atStartOfDay();
        LocalDateTime startOfTomorrow = today.plusDays(1).atStartOfDay();
        BigDecimal dailyNet = transactionRepository.calculateNetChangeBetween(startOfToday, startOfTomorrow);
        dto.setDailyNetChange(dailyNet != null ? dailyNet : BigDecimal.ZERO);

        // Weekly totals (last 7 days including today)
        LocalDateTime weekStart = today.minusDays(6).atStartOfDay();
        BigDecimal weeklyIncome = transactionRepository.sumNetAmountByTypeAndDateRange(
                TransactionType.INCOME, weekStart, startOfTomorrow);
        BigDecimal weeklyExpense = transactionRepository.sumNetAmountByTypeAndDateRange(
                TransactionType.EXPENSE, weekStart, startOfTomorrow);
        dto.setWeeklyIncome(weeklyIncome != null ? weeklyIncome : BigDecimal.ZERO);
        dto.setWeeklyExpense(weeklyExpense != null ? weeklyExpense : BigDecimal.ZERO);

        // Savings Goals aggregate
        List<SavingsGoal> goals = savingsGoalRepository.findAllByOrderByCreatedAtDesc();
        dto.setSavingsGoals(goals);
        BigDecimal totalTarget = goals.stream()
                .map(SavingsGoal::getTargetAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCollected = goals.stream()
                .map(SavingsGoal::getCollectedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        dto.setTotalSavingsTarget(totalTarget);
        dto.setTotalSavingsCollected(totalCollected);
        if (totalTarget.compareTo(BigDecimal.ZERO) > 0) {
            int pct = totalCollected.multiply(BigDecimal.valueOf(100))
                    .divide(totalTarget, 0, RoundingMode.HALF_UP)
                    .intValue();
            dto.setSavingsProgressPercentage(Math.min(100, Math.max(0, pct)));
        }

        // Featured wishlist (latest NOT_PURCHASED item)
        wishlistRepository.findTopByStatusOrderByAddedDateDesc(WishlistStatus.NOT_PURCHASED)
                .ifPresent(dto::setFeaturedWishlist);

        return dto;
    }

    public ChartDataDto getWeeklyChartData() {
        ChartDataDto chart = new ChartDataDto();
        LocalDate today = LocalDate.now();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd-MM-yyyy");

        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            LocalDateTime start = day.atStartOfDay();
            LocalDateTime end = day.plusDays(1).atStartOfDay();

            BigDecimal income = transactionRepository.sumNetAmountByTypeAndDateRange(
                    TransactionType.INCOME, start, end);
            BigDecimal expense = transactionRepository.sumNetAmountByTypeAndDateRange(
                    TransactionType.EXPENSE, start, end);

            chart.getLabels().add(day.format(fmt));
            chart.getIncomes().add(income != null ? income : BigDecimal.ZERO);
            chart.getExpenses().add(expense != null ? expense : BigDecimal.ZERO);
        }
        return chart;
    }
}

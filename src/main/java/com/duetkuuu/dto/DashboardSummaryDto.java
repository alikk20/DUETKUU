package com.duetkuuu.dto;

import com.duetkuuu.entity.CashDenomination;
import com.duetkuuu.entity.EssentialFund;
import com.duetkuuu.entity.SavingsGoal;
import com.duetkuuu.entity.WishlistItem;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class DashboardSummaryDto {

    private boolean initialSetupCompleted;
    private BigDecimal dailyNetChange = BigDecimal.ZERO;
    private BigDecimal cashBalance = BigDecimal.ZERO;
    private BigDecimal saldoBalance = BigDecimal.ZERO;
    private BigDecimal totalPrimaryFinance = BigDecimal.ZERO;
    private BigDecimal essentialFundBalance = BigDecimal.ZERO;
    private BigDecimal totalAssets = BigDecimal.ZERO;

    private WishlistItem featuredWishlist;
    private List<CashDenomination> initialDenominations = new ArrayList<>();

    private BigDecimal totalSavingsTarget = BigDecimal.ZERO;
    private BigDecimal totalSavingsCollected = BigDecimal.ZERO;
    private int savingsProgressPercentage = 0;
    private List<SavingsGoal> savingsGoals = new ArrayList<>();

    private EssentialFund essentialFund;
    private int essentialProgressPercentage = 0;

    private BigDecimal weeklyIncome = BigDecimal.ZERO;
    private BigDecimal weeklyExpense = BigDecimal.ZERO;

    public boolean isInitialSetupCompleted() {
        return initialSetupCompleted;
    }

    public void setInitialSetupCompleted(boolean initialSetupCompleted) {
        this.initialSetupCompleted = initialSetupCompleted;
    }

    public BigDecimal getDailyNetChange() {
        return dailyNetChange;
    }

    public void setDailyNetChange(BigDecimal dailyNetChange) {
        this.dailyNetChange = dailyNetChange;
    }

    public BigDecimal getCashBalance() {
        return cashBalance;
    }

    public void setCashBalance(BigDecimal cashBalance) {
        this.cashBalance = cashBalance;
    }

    public BigDecimal getSaldoBalance() {
        return saldoBalance;
    }

    public void setSaldoBalance(BigDecimal saldoBalance) {
        this.saldoBalance = saldoBalance;
    }

    public BigDecimal getTotalPrimaryFinance() {
        return totalPrimaryFinance;
    }

    public void setTotalPrimaryFinance(BigDecimal totalPrimaryFinance) {
        this.totalPrimaryFinance = totalPrimaryFinance;
    }

    public BigDecimal getEssentialFundBalance() {
        return essentialFundBalance;
    }

    public void setEssentialFundBalance(BigDecimal essentialFundBalance) {
        this.essentialFundBalance = essentialFundBalance;
    }

    public BigDecimal getTotalAssets() {
        return totalAssets;
    }

    public void setTotalAssets(BigDecimal totalAssets) {
        this.totalAssets = totalAssets;
    }

    public WishlistItem getFeaturedWishlist() {
        return featuredWishlist;
    }

    public void setFeaturedWishlist(WishlistItem featuredWishlist) {
        this.featuredWishlist = featuredWishlist;
    }

    public List<CashDenomination> getInitialDenominations() {
        return initialDenominations;
    }

    public void setInitialDenominations(List<CashDenomination> initialDenominations) {
        this.initialDenominations = initialDenominations;
    }

    public BigDecimal getTotalSavingsTarget() {
        return totalSavingsTarget;
    }

    public void setTotalSavingsTarget(BigDecimal totalSavingsTarget) {
        this.totalSavingsTarget = totalSavingsTarget;
    }

    public BigDecimal getTotalSavingsCollected() {
        return totalSavingsCollected;
    }

    public void setTotalSavingsCollected(BigDecimal totalSavingsCollected) {
        this.totalSavingsCollected = totalSavingsCollected;
    }

    public int getSavingsProgressPercentage() {
        return savingsProgressPercentage;
    }

    public void setSavingsProgressPercentage(int savingsProgressPercentage) {
        this.savingsProgressPercentage = savingsProgressPercentage;
    }

    public List<SavingsGoal> getSavingsGoals() {
        return savingsGoals;
    }

    public void setSavingsGoals(List<SavingsGoal> savingsGoals) {
        this.savingsGoals = savingsGoals;
    }

    public EssentialFund getEssentialFund() {
        return essentialFund;
    }

    public void setEssentialFund(EssentialFund essentialFund) {
        this.essentialFund = essentialFund;
    }

    public int getEssentialProgressPercentage() {
        return essentialProgressPercentage;
    }

    public void setEssentialProgressPercentage(int essentialProgressPercentage) {
        this.essentialProgressPercentage = essentialProgressPercentage;
    }

    public BigDecimal getWeeklyIncome() {
        return weeklyIncome;
    }

    public void setWeeklyIncome(BigDecimal weeklyIncome) {
        this.weeklyIncome = weeklyIncome;
    }

    public BigDecimal getWeeklyExpense() {
        return weeklyExpense;
    }

    public void setWeeklyExpense(BigDecimal weeklyExpense) {
        this.weeklyExpense = weeklyExpense;
    }
}

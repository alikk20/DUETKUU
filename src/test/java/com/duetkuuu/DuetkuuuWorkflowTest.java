package com.duetkuuu;

import com.duetkuuu.dto.ChartDataDto;
import com.duetkuuu.dto.DashboardSummaryDto;
import com.duetkuuu.dto.InitialSetupForm;
import com.duetkuuu.dto.TransactionForm;
import com.duetkuuu.entity.EssentialFund;
import com.duetkuuu.entity.EssentialFundTransaction;
import com.duetkuuu.entity.SavingsGoal;
import com.duetkuuu.entity.Transaction;
import com.duetkuuu.entity.enums.*;
import com.duetkuuu.repository.EssentialFundTransactionRepository;
import com.duetkuuu.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DuetkuuuWorkflowTest {

    @Autowired private SetupService setupService;
    @Autowired private TransactionService transactionService;
    @Autowired private SavingsGoalService savingsGoalService;
    @Autowired private EssentialFundService essentialFundService;
    @Autowired private WishlistService wishlistService;
    @Autowired private DashboardService dashboardService;
    @Autowired private BackupService backupService;
    @Autowired private EssentialFundTransactionRepository essentialFundTransactionRepository;
    @Autowired private MockMvc mockMvc;

    @Test
    void fullFinancialWorkflowIsConsistent() throws Exception {
        // 1. Initial Setup: Cash = 3x100k = 300.000, Saldo = 4.700.000
        InitialSetupForm setup = new InitialSetupForm();
        setup.getQuantities().put(100000, 3);
        setup.setInitialSaldo(new BigDecimal("4700000"));
        setupService.completeInitialSetup(setup);

        DashboardSummaryDto s1 = dashboardService.getSummary();
        assertThat(s1.isInitialSetupCompleted()).isTrue();
        assertThat(s1.getCashBalance()).isEqualByComparingTo("300000");
        assertThat(s1.getSaldoBalance()).isEqualByComparingTo("4700000");
        assertThat(s1.getTotalPrimaryFinance()).isEqualByComparingTo("5000000");

        // 2. Split Income: ShopeeFood 120.000 -> Cash 70.000 + Saldo 50.000
        TransactionForm incomeForm = new TransactionForm();
        incomeForm.setTransactionDate(LocalDateTime.now());
        incomeForm.setType(TransactionType.INCOME);
        incomeForm.setCategory("ShopeeFood");
        incomeForm.setAmount(new BigDecimal("120000"));
        incomeForm.setSourceFund(FundSource.SPLIT);
        incomeForm.setCashAmount(new BigDecimal("70000"));
        incomeForm.setSaldoAmount(new BigDecimal("50000"));
        incomeForm.setDescription("Orderan ShopeeFood");
        Transaction incomeTx = transactionService.createTransaction(incomeForm);

        // 3. Expense: Makan 20.000 from Cash
        TransactionForm expenseForm = new TransactionForm();
        expenseForm.setTransactionDate(LocalDateTime.now());
        expenseForm.setType(TransactionType.EXPENSE);
        expenseForm.setCategory("Makan");
        expenseForm.setAmount(new BigDecimal("20000"));
        expenseForm.setSourceFund(FundSource.CASH);
        expenseForm.setDescription("Nasi goreng");
        Transaction expenseTx = transactionService.createTransaction(expenseForm);

        // 4. Internal Transfer: Cash -> Saldo 50.000 (does not affect net report)
        TransactionForm transferForm = new TransactionForm();
        transferForm.setTransactionDate(LocalDateTime.now());
        transferForm.setType(TransactionType.TRANSFER);
        transferForm.setAmount(new BigDecimal("50000"));
        transferForm.setSourceFund(FundSource.CASH);
        transactionService.createTransaction(transferForm);

        DashboardSummaryDto s2 = dashboardService.getSummary();
        // Cash: 300k + 70k - 20k - 50k = 300k
        // Saldo: 4.700k + 50k + 50k = 4.800k
        // Daily net change: +120k - 20k = +100k (Transfer excluded)
        assertThat(s2.getCashBalance()).isEqualByComparingTo("300000");
        assertThat(s2.getSaldoBalance()).isEqualByComparingTo("4800000");
        assertThat(s2.getDailyNetChange()).isEqualByComparingTo("100000");

        // Edit expense from 20k to 30k -> Cash becomes 290k, Daily net becomes +90k
        expenseForm.setAmount(new BigDecimal("30000"));
        transactionService.updateTransaction(expenseTx.getId(), expenseForm);
        assertThat(dashboardService.getSummary().getCashBalance()).isEqualByComparingTo("290000");
        assertThat(dashboardService.getSummary().getDailyNetChange()).isEqualByComparingTo("90000");

        // Delete expense -> Cash returns to 320k, Daily net becomes +120k
        transactionService.deleteTransaction(expenseTx.getId());
        assertThat(dashboardService.getSummary().getCashBalance()).isEqualByComparingTo("320000");
        assertThat(dashboardService.getSummary().getDailyNetChange()).isEqualByComparingTo("120000");

        // Validation: Overdraft expense must fail
        TransactionForm overdraft = new TransactionForm();
        overdraft.setType(TransactionType.EXPENSE);
        overdraft.setAmount(new BigDecimal("99999999"));
        overdraft.setSourceFund(FundSource.CASH);
        assertThatThrownBy(() -> transactionService.createTransaction(overdraft))
                .isInstanceOf(IllegalArgumentException.class);

        // 5. Virtual Savings Goal: must NOT change Cash, Saldo, or Total Assets
        SavingsGoal goal = savingsGoalService.createGoal("Target HP", new BigDecimal("3000000"), BigDecimal.ZERO, "Tabungan");
        savingsGoalService.adjustAllocation(goal.getId(), GoalTransactionType.ADD, AllocationMethod.MANUAL,
                new BigDecimal("1500000"), "Alokasi virtual");
        DashboardSummaryDto s3 = dashboardService.getSummary();
        assertThat(s3.getCashBalance()).isEqualByComparingTo("320000");
        assertThat(s3.getSaldoBalance()).isEqualByComparingTo("4800000");
        assertThat(s3.getTotalAssets()).isEqualByComparingTo("5120000");

        // Auto-allocation via transaction, then delete transaction -> goal reverts automatically
        TransactionForm autoAllocTxForm = new TransactionForm();
        autoAllocTxForm.setTransactionDate(LocalDateTime.now());
        autoAllocTxForm.setType(TransactionType.INCOME);
        autoAllocTxForm.setCategory("ShopeeFood");
        autoAllocTxForm.setAmount(new BigDecimal("100000"));
        autoAllocTxForm.setSourceFund(FundSource.CASH);
        autoAllocTxForm.setSavingsGoalId(goal.getId());
        autoAllocTxForm.setGoalAllocationAmount(new BigDecimal("50000"));
        Transaction autoAllocTx = transactionService.createTransaction(autoAllocTxForm);
        assertThat(savingsGoalService.findAll().get(0).getCollectedAmount()).isEqualByComparingTo("1550000");

        transactionService.deleteTransaction(autoAllocTx.getId());
        assertThat(savingsGoalService.findAll().get(0).getCollectedAmount()).isEqualByComparingTo("1500000");

        // 6. Essential Fund (Kebutuhan Pokok)
        essentialFundService.allocate(FundSource.CASH, new BigDecimal("30000"), "Sisihkan oli", LocalDateTime.now());
        DashboardSummaryDto s4 = dashboardService.getSummary();
        // Cash: 320k - 30k = 290k; Essential: 30k; Total Assets still 5.120k
        assertThat(s4.getCashBalance()).isEqualByComparingTo("290000");
        assertThat(s4.getEssentialFundBalance()).isEqualByComparingTo("30000");
        assertThat(s4.getTotalAssets()).isEqualByComparingTo("5120000");

        // Use Essential Fund 15k for Oli Gardan -> Cash stays 290k, Essential becomes 15k
        essentialFundService.useFund(EssentialCategory.OLI_GARDAN, new BigDecimal("15000"), "Ganti oli gardan", LocalDateTime.now());
        assertThat(dashboardService.getSummary().getCashBalance()).isEqualByComparingTo("290000");
        assertThat(dashboardService.getSummary().getEssentialFundBalance()).isEqualByComparingTo("15000");

        // Edit Essential allocation from 30k to 40k
        EssentialFund ef = essentialFundService.getFund();
        List<EssentialFundTransaction> efHistory = essentialFundTransactionRepository
                .findByEssentialFundIdOrderByTransactionDateDescIdDesc(ef.getId());
        EssentialFundTransaction allocTx = efHistory.stream()
                .filter(t -> t.getType() == EssentialTransactionType.ALLOCATE)
                .findFirst().orElseThrow();
        essentialFundService.updateTransaction(allocTx.getId(), FundSource.CASH, null, new BigDecimal("40000"), "Revisi");
        assertThat(dashboardService.getSummary().getCashBalance()).isEqualByComparingTo("280000");
        assertThat(dashboardService.getSummary().getEssentialFundBalance()).isEqualByComparingTo("25000");

        // 7. Wishlist
        var wish = wishlistService.create("iPhone 13", new BigDecimal("8500000"), "Target tahun ini");
        assertThat(dashboardService.getSummary().getFeaturedWishlist().getItemName()).isEqualTo("iPhone 13");
        wishlistService.toggleStatus(wish.getId());
        assertThat(dashboardService.getSummary().getFeaturedWishlist()).isNull();

        // 8. Chart & Backup & All MVC Routes
        ChartDataDto chart = dashboardService.getWeeklyChartData();
        assertThat(chart.getLabels()).hasSize(7);
        assertThat(chart.getIncomes().get(6)).isEqualByComparingTo("120000");

        String sql = new String(backupService.generateSqlBackup(), StandardCharsets.UTF_8);
        assertThat(sql).contains("transactions", "essential_funds", "wishlist");

        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/transactions")).andExpect(status().isOk());
        mockMvc.perform(get("/transactions/new")).andExpect(status().isOk());
        mockMvc.perform(get("/savings-goals")).andExpect(status().isOk());
        mockMvc.perform(get("/essential-funds")).andExpect(status().isOk());
        mockMvc.perform(get("/wishlist")).andExpect(status().isOk());
        mockMvc.perform(get("/settings")).andExpect(status().isOk());
        mockMvc.perform(get("/api/report/weekly-chart")).andExpect(status().isOk());
    }

    @Test
    void setupEndpointCompletesInitialSetupViaHttpPost() throws Exception {
        mockMvc.perform(post("/setup/complete")
                        .param("qty_100000", "2")
                        .param("qty_50000", "1")
                        .param("initialSaldo", "500000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));

        DashboardSummaryDto summary = dashboardService.getSummary();
        assertThat(summary.isInitialSetupCompleted()).isTrue();
        assertThat(summary.getCashBalance()).isEqualByComparingTo("250000");
        assertThat(summary.getSaldoBalance()).isEqualByComparingTo("500000");

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("id=\"initialSetupModal\""))));

        // Reconcile +50k Cash (income) -> Cash becomes 300k, Daily net +50k
        mockMvc.perform(post("/transactions/reconcile")
                        .param("qty_100000", "3")
                        .param("actualSaldo", "500000")
                        .param("description", "Hitung ulang sore"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));

        assertThat(dashboardService.getSummary().getCashBalance()).isEqualByComparingTo("300000");
        assertThat(dashboardService.getSummary().getDailyNetChange()).isEqualByComparingTo("50000");

        // Reconcile -20k Cash (forgot snack/parking) -> Cash becomes 280k, Daily net +30k
        mockMvc.perform(post("/transactions/reconcile")
                        .param("qty_100000", "2")
                        .param("qty_50000", "1")
                        .param("qty_20000", "1")
                        .param("qty_10000", "1")
                        .param("actualSaldo", "500000")
                        .param("description", "Parkir dan ngemil"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));

        assertThat(dashboardService.getSummary().getCashBalance()).isEqualByComparingTo("280000");
        assertThat(dashboardService.getSummary().getDailyNetChange()).isEqualByComparingTo("30000");

        // Reconcile +50k Saldo with allocation to SavingsGoal
        SavingsGoal goal = savingsGoalService.createGoal("Target Baru", new BigDecimal("1000000"), BigDecimal.ZERO, null);
        mockMvc.perform(post("/transactions/reconcile")
                        .param("qty_100000", "2")
                        .param("qty_50000", "1")
                        .param("qty_20000", "1")
                        .param("qty_10000", "1")
                        .param("actualSaldo", "550000")
                        .param("savingsGoalId", goal.getId().toString())
                        .param("goalAllocationAmount", "50000")
                        .param("description", "Pendapatan masuk target"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));

        assertThat(dashboardService.getSummary().getSaldoBalance()).isEqualByComparingTo("550000");
        assertThat(savingsGoalService.findAll().get(0).getCollectedAmount()).isEqualByComparingTo("50000");
    }
}

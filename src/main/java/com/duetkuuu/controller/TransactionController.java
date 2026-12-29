package com.duetkuuu.controller;

import com.duetkuuu.dto.DashboardSummaryDto;
import com.duetkuuu.dto.InitialSetupForm;
import com.duetkuuu.dto.TransactionForm;
import com.duetkuuu.entity.Transaction;
import com.duetkuuu.entity.enums.FundSource;
import com.duetkuuu.entity.enums.TransactionType;
import com.duetkuuu.repository.SavingsGoalRepository;
import com.duetkuuu.service.DashboardService;
import com.duetkuuu.service.SetupService;
import com.duetkuuu.service.TransactionService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@Controller
@RequestMapping("/transactions")
public class TransactionController {

    private final TransactionService transactionService;
    private final SavingsGoalRepository savingsGoalRepository;
    private final DashboardService dashboardService;
    private final SetupService setupService;

    public TransactionController(TransactionService transactionService,
                                 SavingsGoalRepository savingsGoalRepository,
                                 DashboardService dashboardService,
                                 SetupService setupService) {
        this.transactionService = transactionService;
        this.savingsGoalRepository = savingsGoalRepository;
        this.dashboardService = dashboardService;
        this.setupService = setupService;
    }

    @GetMapping
    public String history(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                          @RequestParam(required = false) TransactionType type,
                          @RequestParam(required = false) String category,
                          @RequestParam(required = false) String keyword,
                          @RequestParam(defaultValue = "0") int page,
                          @RequestParam(defaultValue = "dateDesc") String sort,
                          Model model) {
        Sort sortObj = switch (sort) {
            case "dateAsc" -> Sort.by(Sort.Direction.ASC, "transactionDate", "id");
            case "amountDesc" -> Sort.by(Sort.Direction.DESC, "amount");
            case "amountAsc" -> Sort.by(Sort.Direction.ASC, "amount");
            default -> Sort.by(Sort.Direction.DESC, "transactionDate", "id");
        };
        Pageable pageable = PageRequest.of(Math.max(0, page), 15, sortObj);
        Page<Transaction> txPage = transactionService.searchTransactions(startDate, endDate, type, category, keyword, pageable);

        model.addAttribute("transactions", txPage);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("selectedType", type);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("keyword", keyword);
        model.addAttribute("sort", sort);
        model.addAttribute("expenseCategories", TransactionService.EXPENSE_CATEGORIES);
        model.addAttribute("incomeCategories", TransactionService.INCOME_CATEGORIES);
        model.addAttribute("activeMenu", "history");
        return "transactions/history";
    }

    @GetMapping("/new")
    public String newTransactionForm(@RequestParam(required = false) TransactionType type,
                                     @RequestParam(required = false) FundSource source,
                                     Model model) {
        TransactionForm form = new TransactionForm();
        if (type != null) form.setType(type);
        if (source != null) form.setSourceFund(source);
        populateFormModel(model, form, false);
        return "transactions/form";
    }

    @PostMapping
    public String create(@ModelAttribute TransactionForm form, RedirectAttributes redirectAttributes) {
        try {
            transactionService.createTransaction(form);
            redirectAttributes.addFlashAttribute("successMessage", "Transaksi berhasil dicatat.");
            return "redirect:/";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/transactions/new";
        }
    }

    @PostMapping("/reconcile")
    public String reconcile(@RequestParam Map<String, String> params,
                            @RequestParam(required = false) Long savingsGoalId,
                            @RequestParam(required = false) BigDecimal goalAllocationAmount,
                            RedirectAttributes redirectAttributes) {
        try {
            InitialSetupForm form = new InitialSetupForm();
            for (int denom : InitialSetupForm.DENOMINATIONS) {
                String raw = params.get("qty_" + denom);
                int qty = (raw != null && !raw.isBlank()) ? Integer.parseInt(raw.trim()) : 0;
                form.getQuantities().put(denom, Math.max(0, qty));
            }
            String rawSaldo = params.get("actualSaldo");
            form.setInitialSaldo((rawSaldo != null && !rawSaldo.isBlank())
                    ? new BigDecimal(rawSaldo.trim())
                    : BigDecimal.ZERO);

            Transaction tx = transactionService.reconcileActualBalance(
                    form, params.get("description"), savingsGoalId, goalAllocationAmount);
            if (tx == null) {
                redirectAttributes.addFlashAttribute("successMessage",
                        savingsGoalId != null && goalAllocationAmount != null && goalAllocationAmount.compareTo(BigDecimal.ZERO) > 0
                                ? "Alokasi target keuangan berhasil disimpan."
                                : "Jumlah keuangan sama dengan sebelumnya (tidak ada selisih).");
            } else {
                redirectAttributes.addFlashAttribute("successMessage", "Hitung ulang keuangan berhasil dicatat (" + tx.getType().getLabel() + ").");
            }
            return "redirect:/";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/transactions/new";
        }
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Transaction tx = transactionService.getById(id);
        populateFormModel(model, transactionService.toForm(tx), true);
        return "transactions/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id,
                         @ModelAttribute TransactionForm form,
                         RedirectAttributes redirectAttributes) {
        try {
            transactionService.updateTransaction(id, form);
            redirectAttributes.addFlashAttribute("successMessage", "Transaksi berhasil diperbarui.");
            return "redirect:/transactions";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/transactions/" + id + "/edit";
        }
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            transactionService.deleteTransaction(id);
            redirectAttributes.addFlashAttribute("successMessage", "Transaksi berhasil dihapus dan saldo diperbarui.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/transactions";
    }

    private void populateFormModel(Model model, TransactionForm form, boolean isEdit) {
        DashboardSummaryDto summary = dashboardService.getSummary();
        InitialSetupForm actualForm = setupService.getCurrentInitialForm();
        actualForm.setInitialSaldo(summary.getSaldoBalance());

        model.addAttribute("form", form);
        model.addAttribute("isEdit", isEdit);
        model.addAttribute("currentCash", summary.getCashBalance());
        model.addAttribute("currentSaldo", summary.getSaldoBalance());
        model.addAttribute("actualForm", actualForm);
        model.addAttribute("expenseCategories", TransactionService.EXPENSE_CATEGORIES);
        model.addAttribute("incomeCategories", TransactionService.INCOME_CATEGORIES);
        model.addAttribute("savingsGoals", savingsGoalRepository.findAllByOrderByCreatedAtDesc());
        model.addAttribute("activeMenu", isEdit ? "history" : "new-transaction");
    }
}

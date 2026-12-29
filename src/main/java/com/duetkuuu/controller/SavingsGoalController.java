package com.duetkuuu.controller;

import com.duetkuuu.dto.DashboardSummaryDto;
import com.duetkuuu.entity.enums.AllocationMethod;
import com.duetkuuu.entity.enums.GoalTransactionType;
import com.duetkuuu.service.DashboardService;
import com.duetkuuu.service.SavingsGoalService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/savings-goals")
public class SavingsGoalController {

    private final SavingsGoalService savingsGoalService;
    private final DashboardService dashboardService;

    public SavingsGoalController(SavingsGoalService savingsGoalService,
                                 DashboardService dashboardService) {
        this.savingsGoalService = savingsGoalService;
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public String index(Model model) {
        DashboardSummaryDto summary = dashboardService.getSummary();
        model.addAttribute("goals", savingsGoalService.findAll());
        model.addAttribute("history", savingsGoalService.findRecentHistory());
        model.addAttribute("totalPrimaryFinance", summary.getTotalPrimaryFinance());
        model.addAttribute("cashBalance", summary.getCashBalance());
        model.addAttribute("saldoBalance", summary.getSaldoBalance());
        model.addAttribute("activeMenu", "savings");
        return "savings/index";
    }

    @PostMapping
    public String create(@RequestParam String name,
                         @RequestParam BigDecimal targetAmount,
                         @RequestParam(defaultValue = "0") BigDecimal collectedAmount,
                         @RequestParam(required = false) String notes,
                         RedirectAttributes redirectAttributes) {
        try {
            savingsGoalService.createGoal(name, targetAmount, collectedAmount, notes);
            redirectAttributes.addFlashAttribute("successMessage", "Target keuangan berhasil ditambahkan.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/savings-goals";
    }

    @PostMapping("/{id}/update")
    public String update(@PathVariable Long id,
                         @RequestParam String name,
                         @RequestParam BigDecimal targetAmount,
                         @RequestParam(required = false) String notes,
                         RedirectAttributes redirectAttributes) {
        try {
            savingsGoalService.updateGoal(id, name, targetAmount, notes);
            redirectAttributes.addFlashAttribute("successMessage", "Target keuangan berhasil diperbarui.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/savings-goals";
    }

    @PostMapping("/{id}/allocate")
    public String allocate(@PathVariable Long id,
                           @RequestParam GoalTransactionType type,
                           @RequestParam(defaultValue = "MANUAL") AllocationMethod method,
                           @RequestParam BigDecimal amount,
                           @RequestParam(required = false) String notes,
                           RedirectAttributes redirectAttributes) {
        try {
            savingsGoalService.adjustAllocation(id, type, method, amount, notes);
            redirectAttributes.addFlashAttribute("successMessage", "Alokasi tabungan berhasil diperbarui.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/savings-goals";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        savingsGoalService.deleteGoal(id);
        redirectAttributes.addFlashAttribute("successMessage", "Target keuangan dihapus.");
        return "redirect:/savings-goals";
    }
}

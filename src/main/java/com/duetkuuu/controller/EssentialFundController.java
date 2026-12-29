package com.duetkuuu.controller;

import com.duetkuuu.entity.enums.EssentialCategory;
import com.duetkuuu.entity.enums.FundSource;
import com.duetkuuu.service.EssentialFundService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/essential-funds")
public class EssentialFundController {

    private final EssentialFundService essentialFundService;

    public EssentialFundController(EssentialFundService essentialFundService) {
        this.essentialFundService = essentialFundService;
    }

    @GetMapping
    public String index(Model model) {
        model.addAttribute("fund", essentialFundService.getFund());
        model.addAttribute("history", essentialFundService.getHistory());
        model.addAttribute("activeMenu", "essential");
        return "essential/index";
    }

    @PostMapping("/allocate")
    public String allocate(@RequestParam FundSource sourceFund,
                           @RequestParam BigDecimal amount,
                           @RequestParam(required = false) String notes,
                           RedirectAttributes redirectAttributes) {
        try {
            essentialFundService.allocate(sourceFund, amount, notes, LocalDateTime.now());
            redirectAttributes.addFlashAttribute("successMessage", "Dana berhasil disisihkan ke Kebutuhan Pokok.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/essential-funds";
    }

    @PostMapping("/use")
    public String use(@RequestParam EssentialCategory category,
                      @RequestParam BigDecimal amount,
                      @RequestParam(required = false) String notes,
                      RedirectAttributes redirectAttributes) {
        try {
            essentialFundService.useFund(category, amount, notes, LocalDateTime.now());
            redirectAttributes.addFlashAttribute("successMessage", "Penggunaan dana Kebutuhan Pokok berhasil dicatat.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/essential-funds";
    }

    @PostMapping("/transactions/{id}/update")
    public String updateTransaction(@PathVariable Long id,
                                    @RequestParam(required = false) FundSource sourceFund,
                                    @RequestParam(required = false) EssentialCategory category,
                                    @RequestParam BigDecimal amount,
                                    @RequestParam(required = false) String notes,
                                    RedirectAttributes redirectAttributes) {
        try {
            essentialFundService.updateTransaction(id, sourceFund, category, amount, notes);
            redirectAttributes.addFlashAttribute("successMessage", "Transaksi Kebutuhan Pokok berhasil diperbarui.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/essential-funds";
    }
}

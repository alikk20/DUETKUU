package com.duetkuuu.controller;

import com.duetkuuu.dto.InitialSetupForm;
import com.duetkuuu.service.SetupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.Map;

@Controller
public class SetupController {

    private static final Logger log = LoggerFactory.getLogger(SetupController.class);
    private final SetupService setupService;

    public SetupController(SetupService setupService) {
        this.setupService = setupService;
    }

    @PostMapping("/setup/complete")
    public String completeSetup(@RequestParam Map<String, String> params,
                                RedirectAttributes redirectAttributes) {
        log.info("Menerima request /setup/complete dengan params: {}", params);
        try {
            InitialSetupForm form = parseForm(params);
            setupService.completeInitialSetup(form);
            log.info("Initial setup berhasil disimpan ke database.");
            redirectAttributes.addFlashAttribute("successMessage", "Pengaturan awal berhasil disimpan!");
        } catch (Exception e) {
            log.error("Gagal menyimpan pengaturan awal", e);
            redirectAttributes.addFlashAttribute("errorMessage", "Gagal menyimpan pengaturan awal: " + e.getMessage());
        }
        return "redirect:/";
    }

    private InitialSetupForm parseForm(Map<String, String> params) {
        InitialSetupForm form = new InitialSetupForm();
        for (int denom : InitialSetupForm.DENOMINATIONS) {
            String raw = params.get("qty_" + denom);
            int qty = (raw != null && !raw.isBlank()) ? Integer.parseInt(raw.trim()) : 0;
            form.getQuantities().put(denom, Math.max(0, qty));
        }
        String rawSaldo = params.get("initialSaldo");
        BigDecimal saldo = (rawSaldo != null && !rawSaldo.isBlank())
                ? new BigDecimal(rawSaldo.trim())
                : BigDecimal.ZERO;
        form.setInitialSaldo(saldo);
        return form;
    }
}

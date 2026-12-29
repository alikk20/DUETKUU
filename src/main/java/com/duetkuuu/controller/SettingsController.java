package com.duetkuuu.controller;

import com.duetkuuu.dto.InitialSetupForm;
import com.duetkuuu.service.BackupService;
import com.duetkuuu.service.SetupService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Controller
@RequestMapping("/settings")
public class SettingsController {

    private final SetupService setupService;
    private final BackupService backupService;

    public SettingsController(SetupService setupService, BackupService backupService) {
        this.setupService = setupService;
        this.backupService = backupService;
    }

    @GetMapping
    public String index(Model model) {
        model.addAttribute("initialForm", setupService.getCurrentInitialForm());
        model.addAttribute("activeMenu", "settings");
        return "settings/index";
    }

    @PostMapping("/adjust-initial")
    public String adjustInitial(@RequestParam Map<String, String> params,
                                RedirectAttributes redirectAttributes) {
        try {
            InitialSetupForm form = new InitialSetupForm();
            for (int denom : InitialSetupForm.DENOMINATIONS) {
                String raw = params.get("qty_" + denom);
                int qty = (raw != null && !raw.isBlank()) ? Integer.parseInt(raw.trim()) : 0;
                form.getQuantities().put(denom, Math.max(0, qty));
            }
            String rawSaldo = params.get("initialSaldo");
            form.setInitialSaldo((rawSaldo != null && !rawSaldo.isBlank())
                    ? new BigDecimal(rawSaldo.trim())
                    : BigDecimal.ZERO);

            setupService.adjustInitialBalance(form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Penyesuaian saldo awal berhasil disimpan tanpa menghapus riwayat transaksi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/settings";
    }

    @GetMapping("/backup")
    public ResponseEntity<byte[]> downloadBackup() {
        byte[] sqlBytes = backupService.generateSqlBackup();
        String filename = "duetkuuu_backup_" +
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".sql";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(sqlBytes);
    }
}

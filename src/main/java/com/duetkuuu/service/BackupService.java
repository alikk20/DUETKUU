package com.duetkuuu.service;

import com.duetkuuu.entity.*;
import com.duetkuuu.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class BackupService {

    @Value("${duetkuuu.db.host:localhost}")
    private String dbHost;

    @Value("${duetkuuu.db.port:3306}")
    private String dbPort;

    @Value("${duetkuuu.db.name:duetkuuu_db}")
    private String dbName;

    @Value("${duetkuuu.db.username:root}")
    private String dbUser;

    @Value("${duetkuuu.db.password:}")
    private String dbPassword;

    private final AppSettingsRepository appSettingsRepository;
    private final InitialBalanceRepository initialBalanceRepository;
    private final CashDenominationRepository cashDenominationRepository;
    private final TransactionRepository transactionRepository;
    private final SavingsGoalRepository savingsGoalRepository;
    private final SavingsGoalTransactionRepository savingsGoalTransactionRepository;
    private final WishlistRepository wishlistRepository;
    private final EssentialFundRepository essentialFundRepository;
    private final EssentialFundTransactionRepository essentialFundTransactionRepository;

    public BackupService(AppSettingsRepository appSettingsRepository,
                         InitialBalanceRepository initialBalanceRepository,
                         CashDenominationRepository cashDenominationRepository,
                         TransactionRepository transactionRepository,
                         SavingsGoalRepository savingsGoalRepository,
                         SavingsGoalTransactionRepository savingsGoalTransactionRepository,
                         WishlistRepository wishlistRepository,
                         EssentialFundRepository essentialFundRepository,
                         EssentialFundTransactionRepository essentialFundTransactionRepository) {
        this.appSettingsRepository = appSettingsRepository;
        this.initialBalanceRepository = initialBalanceRepository;
        this.cashDenominationRepository = cashDenominationRepository;
        this.transactionRepository = transactionRepository;
        this.savingsGoalRepository = savingsGoalRepository;
        this.savingsGoalTransactionRepository = savingsGoalTransactionRepository;
        this.wishlistRepository = wishlistRepository;
        this.essentialFundRepository = essentialFundRepository;
        this.essentialFundTransactionRepository = essentialFundTransactionRepository;
    }

    @Transactional(readOnly = true)
    public byte[] generateSqlBackup() {
        byte[] dumpViaCli = tryMysqldump();
        if (dumpViaCli != null && dumpViaCli.length > 0) {
            return dumpViaCli;
        }
        return generateLogicalSqlDump().getBytes(StandardCharsets.UTF_8);
    }

    private byte[] tryMysqldump() {
        try {
            List<String> cmd = new ArrayList<>();
            cmd.add("mysqldump");
            cmd.add("-h");
            cmd.add(dbHost);
            cmd.add("-P");
            cmd.add(dbPort);
            cmd.add("-u");
            cmd.add(dbUser);
            if (dbPassword != null && !dbPassword.isEmpty()) {
                cmd.add("-p" + dbPassword);
            }
            cmd.add("--single-transaction");
            cmd.add(dbName);

            Process process = new ProcessBuilder(cmd).start();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (InputStream is = process.getInputStream()) {
                is.transferTo(out);
            }
            int exit = process.waitFor();
            if (exit == 0 && out.size() > 0) {
                return out.toByteArray();
            }
        } catch (Exception ignored) {
            // Fallback to logical SQL dump
        }
        return null;
    }

    private String generateLogicalSqlDump() {
        StringBuilder sb = new StringBuilder();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        sb.append("-- DUETKUUU Logical SQL Backup\n");
        sb.append("-- Generated at: ").append(LocalDateTime.now().format(fmt)).append("\n");
        sb.append("USE ").append(dbName).append(";\n\n");
        sb.append("SET FOREIGN_KEY_CHECKS=0;\n\n");

        for (AppSettings s : appSettingsRepository.findAll()) {
            sb.append(String.format(
                    "REPLACE INTO app_settings (id, initial_setup_completed, app_name, created_at, updated_at) VALUES (%d, %b, %s, %s, %s);\n",
                    s.getId(), s.isInitialSetupCompleted(), sqlStr(s.getAppName()), sqlDate(s.getCreatedAt(), fmt), sqlDate(s.getUpdatedAt(), fmt)
            ));
        }

        for (InitialBalance b : initialBalanceRepository.findAll()) {
            sb.append(String.format(
                    "REPLACE INTO initial_balance (id, initial_cash, initial_saldo, current_cash, current_saldo, setup_at, updated_at) VALUES (%d, %s, %s, %s, %s, %s, %s);\n",
                    b.getId(), b.getInitialCash(), b.getInitialSaldo(), b.getCurrentCash(), b.getCurrentSaldo(),
                    sqlDate(b.getSetupAt(), fmt), sqlDate(b.getUpdatedAt(), fmt)
            ));
        }

        for (CashDenomination cd : cashDenominationRepository.findAll()) {
            sb.append(String.format(
                    "REPLACE INTO cash_denominations (id, initial_balance_id, denomination, quantity, subtotal, updated_at) VALUES (%d, %d, %d, %d, %s, %s);\n",
                    cd.getId(), cd.getInitialBalance().getId(), cd.getDenomination(), cd.getQuantity(), cd.getSubtotal(),
                    sqlDate(cd.getUpdatedAt(), fmt)
            ));
        }

        for (Transaction t : transactionRepository.findAll()) {
            sb.append(String.format(
                    "REPLACE INTO transactions (id, transaction_date, type, category, amount, source_fund, target_fund, cash_amount, saldo_amount, description, affects_net_report, created_at, updated_at) VALUES (%d, %s, %s, %s, %s, %s, %s, %s, %s, %s, %b, %s, %s);\n",
                    t.getId(), sqlDate(t.getTransactionDate(), fmt), sqlStr(t.getType().name()), sqlStr(t.getCategory()),
                    t.getAmount(), sqlStr(t.getSourceFund().name()), sqlStr(t.getTargetFund().name()),
                    t.getCashAmount(), t.getSaldoAmount(), sqlStr(t.getDescription()), t.isAffectsNetReport(),
                    sqlDate(t.getCreatedAt(), fmt), sqlDate(t.getUpdatedAt(), fmt)
            ));
        }

        for (SavingsGoal g : savingsGoalRepository.findAll()) {
            sb.append(String.format(
                    "REPLACE INTO savings_goals (id, name, target_amount, collected_amount, notes, created_at, updated_at) VALUES (%d, %s, %s, %s, %s, %s, %s);\n",
                    g.getId(), sqlStr(g.getName()), g.getTargetAmount(), g.getCollectedAmount(), sqlStr(g.getNotes()),
                    sqlDate(g.getCreatedAt(), fmt), sqlDate(g.getUpdatedAt(), fmt)
            ));
        }

        for (SavingsGoalTransaction sgt : savingsGoalTransactionRepository.findAll()) {
            sb.append(String.format(
                    "REPLACE INTO savings_goal_transactions (id, savings_goal_id, transaction_id, type, method, amount, notes, transaction_date) VALUES (%d, %d, %s, %s, %s, %s, %s, %s);\n",
                    sgt.getId(), sgt.getSavingsGoal().getId(),
                    sgt.getTransaction() != null ? sgt.getTransaction().getId().toString() : "NULL",
                    sqlStr(sgt.getType().name()), sqlStr(sgt.getMethod().name()), sgt.getAmount(),
                    sqlStr(sgt.getNotes()), sqlDate(sgt.getTransactionDate(), fmt)
            ));
        }

        for (WishlistItem w : wishlistRepository.findAll()) {
            sb.append(String.format(
                    "REPLACE INTO wishlist (id, item_name, price, notes, status, added_date, updated_at) VALUES (%d, %s, %s, %s, %s, %s, %s);\n",
                    w.getId(), sqlStr(w.getItemName()), w.getPrice(), sqlStr(w.getNotes()), sqlStr(w.getStatus().name()),
                    sqlDate(w.getAddedDate(), fmt), sqlDate(w.getUpdatedAt(), fmt)
            ));
        }

        for (EssentialFund ef : essentialFundRepository.findAll()) {
            sb.append(String.format(
                    "REPLACE INTO essential_funds (id, name, target_amount, current_amount, updated_at) VALUES (%d, %s, %s, %s, %s);\n",
                    ef.getId(), sqlStr(ef.getName()), ef.getTargetAmount(), ef.getCurrentAmount(), sqlDate(ef.getUpdatedAt(), fmt)
            ));
        }

        for (EssentialFundTransaction eft : essentialFundTransactionRepository.findAll()) {
            sb.append(String.format(
                    "REPLACE INTO essential_fund_transactions (id, essential_fund_id, type, source_fund, category, amount, notes, transaction_date, created_at, updated_at) VALUES (%d, %d, %s, %s, %s, %s, %s, %s, %s, %s);\n",
                    eft.getId(), eft.getEssentialFund().getId(), sqlStr(eft.getType().name()), sqlStr(eft.getSourceFund().name()),
                    sqlStr(eft.getCategory().name()), eft.getAmount(), sqlStr(eft.getNotes()),
                    sqlDate(eft.getTransactionDate(), fmt), sqlDate(eft.getCreatedAt(), fmt), sqlDate(eft.getUpdatedAt(), fmt)
            ));
        }

        sb.append("\nSET FOREIGN_KEY_CHECKS=1;\n");
        return sb.toString();
    }

    private String sqlStr(String val) {
        if (val == null) return "NULL";
        return "'" + val.replace("\\", "\\\\").replace("'", "''") + "'";
    }

    private String sqlDate(LocalDateTime dt, DateTimeFormatter fmt) {
        if (dt == null) return "NULL";
        return "'" + dt.format(fmt) + "'";
    }
}

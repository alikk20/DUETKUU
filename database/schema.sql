-- =============================================================================
-- DUETKUUU - Personal Finance Management System
-- Database Schema for MariaDB (duetkuuu_db)
-- =============================================================================

CREATE DATABASE IF NOT EXISTS duetkuuu_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE duetkuuu_db;

-- 1. Application Settings (Initial setup status & app configuration)
CREATE TABLE IF NOT EXISTS app_settings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    initial_setup_completed BOOLEAN NOT NULL DEFAULT FALSE,
    app_name VARCHAR(100) NOT NULL DEFAULT 'DUETKUUU',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 2. Initial & Current Primary Balance (Cash & Saldo)
CREATE TABLE IF NOT EXISTS initial_balance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    initial_cash DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    initial_saldo DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    current_cash DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    current_saldo DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    setup_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 3. Cash Denominations (Pecahan uang tunai saat initial setup / referensi)
CREATE TABLE IF NOT EXISTS cash_denominations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    initial_balance_id BIGINT NOT NULL,
    denomination INT NOT NULL,
    quantity INT NOT NULL DEFAULT 0,
    subtotal DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_cash_denom_balance
        FOREIGN KEY (initial_balance_id) REFERENCES initial_balance(id)
        ON DELETE CASCADE,
    UNIQUE KEY uk_balance_denomination (initial_balance_id, denomination)
) ENGINE=InnoDB;

-- 4. Main Transactions (Pemasukan, Pengeluaran, Transfer, Penyesuaian)
CREATE TABLE IF NOT EXISTS transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_date DATETIME NOT NULL,
    type ENUM('INCOME', 'EXPENSE', 'TRANSFER', 'ADJUSTMENT') NOT NULL,
    category VARCHAR(50) NOT NULL,
    amount DECIMAL(15,2) NOT NULL,
    source_fund ENUM('CASH', 'SALDO', 'SPLIT') NOT NULL,
    target_fund ENUM('CASH', 'SALDO', 'ESSENTIAL_FUND', 'NONE') NOT NULL DEFAULT 'NONE',
    cash_amount DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    saldo_amount DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    description VARCHAR(255),
    affects_net_report BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_transactions_date (transaction_date),
    INDEX idx_transactions_type (type),
    INDEX idx_transactions_category (category)
) ENGINE=InnoDB;

-- 5. Savings Goals (Target Keuangan Virtual)
CREATE TABLE IF NOT EXISTS savings_goals (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    target_amount DECIMAL(15,2) NOT NULL,
    collected_amount DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    notes TEXT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 6. Savings Goal Transactions (Riwayat alokasi target keuangan)
CREATE TABLE IF NOT EXISTS savings_goal_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    savings_goal_id BIGINT NOT NULL,
    transaction_id BIGINT NULL,
    type ENUM('ADD', 'SUBTRACT') NOT NULL,
    method ENUM('AUTOMATIC', 'MANUAL') NOT NULL,
    amount DECIMAL(15,2) NOT NULL,
    notes VARCHAR(255),
    transaction_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_sgt_goal
        FOREIGN KEY (savings_goal_id) REFERENCES savings_goals(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_sgt_transaction
        FOREIGN KEY (transaction_id) REFERENCES transactions(id)
        ON DELETE SET NULL,
    INDEX idx_sgt_date (transaction_date)
) ENGINE=InnoDB;

-- 7. Wishlist
CREATE TABLE IF NOT EXISTS wishlist (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    item_name VARCHAR(150) NOT NULL,
    price DECIMAL(15,2) NOT NULL,
    notes TEXT,
    status ENUM('NOT_PURCHASED', 'PURCHASED') NOT NULL DEFAULT 'NOT_PURCHASED',
    added_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_wishlist_status (status)
) ENGINE=InnoDB;

-- 8. Essential Funds (Dana Kebutuhan Pokok: Oli Mesin, Oli Gardan, Kuota)
CREATE TABLE IF NOT EXISTS essential_funds (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL DEFAULT 'KEBUTUHAN POKOK',
    target_amount DECIMAL(15,2) NOT NULL DEFAULT 150000.00,
    current_amount DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 9. Essential Fund Transactions (Riwayat penyisihan & penggunaan dana kebutuhan pokok)
CREATE TABLE IF NOT EXISTS essential_fund_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    essential_fund_id BIGINT NOT NULL,
    type ENUM('ALLOCATE', 'USE') NOT NULL,
    source_fund ENUM('CASH', 'SALDO', 'ESSENTIAL_FUND') NOT NULL,
    category ENUM('PENYISIHAN', 'OLI_MESIN', 'OLI_GARDAN', 'KUOTA_INTERNET') NOT NULL,
    amount DECIMAL(15,2) NOT NULL,
    notes VARCHAR(255),
    transaction_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_eft_fund
        FOREIGN KEY (essential_fund_id) REFERENCES essential_funds(id)
        ON DELETE CASCADE,
    INDEX idx_eft_date (transaction_date)
) ENGINE=InnoDB;

package com.duetkuuu.entity.enums;

public enum FundSource {
    CASH("Cash"),
    SALDO("Saldo"),
    SPLIT("Cash & Saldo"),
    ESSENTIAL_FUND("Kebutuhan Pokok");

    private final String label;

    FundSource(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

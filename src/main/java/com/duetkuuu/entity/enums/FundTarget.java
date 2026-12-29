package com.duetkuuu.entity.enums;

public enum FundTarget {
    CASH("Cash"),
    SALDO("Saldo"),
    ESSENTIAL_FUND("Kebutuhan Pokok"),
    NONE("-");

    private final String label;

    FundTarget(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

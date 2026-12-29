package com.duetkuuu.entity.enums;

public enum EssentialTransactionType {
    ALLOCATE("Penyisihan Dana"),
    USE("Penggunaan Dana");

    private final String label;

    EssentialTransactionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

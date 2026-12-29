package com.duetkuuu.entity.enums;

public enum GoalTransactionType {
    ADD("Tambah Alokasi"),
    SUBTRACT("Kurangi Alokasi");

    private final String label;

    GoalTransactionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

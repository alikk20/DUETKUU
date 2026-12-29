package com.duetkuuu.entity.enums;

public enum TransactionType {
    INCOME("Pemasukan"),
    EXPENSE("Pengeluaran"),
    TRANSFER("Transfer"),
    ADJUSTMENT("Penyesuaian Saldo");

    private final String label;

    TransactionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

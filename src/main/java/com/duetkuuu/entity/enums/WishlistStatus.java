package com.duetkuuu.entity.enums;

public enum WishlistStatus {
    NOT_PURCHASED("Belum Dibeli"),
    PURCHASED("Sudah Dibeli");

    private final String label;

    WishlistStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

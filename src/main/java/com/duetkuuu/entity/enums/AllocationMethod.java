package com.duetkuuu.entity.enums;

public enum AllocationMethod {
    AUTOMATIC("Otomatis"),
    MANUAL("Manual");

    private final String label;

    AllocationMethod(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

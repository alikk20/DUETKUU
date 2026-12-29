package com.duetkuuu.entity.enums;

public enum EssentialCategory {
    PENYISIHAN("Penyisihan Dana"),
    OLI_MESIN("Oli Mesin"),
    OLI_GARDAN("Oli Gardan"),
    KUOTA_INTERNET("Kuota Internet");

    private final String label;

    EssentialCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

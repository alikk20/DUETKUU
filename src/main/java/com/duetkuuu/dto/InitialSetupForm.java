package com.duetkuuu.dto;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public class InitialSetupForm {

    public static final int[] DENOMINATIONS = {100000, 50000, 20000, 10000, 5000, 2000, 1000};

    private Map<Integer, Integer> quantities = new LinkedHashMap<>();
    private BigDecimal initialSaldo = BigDecimal.ZERO;

    public InitialSetupForm() {
        for (int denom : DENOMINATIONS) {
            quantities.put(denom, 0);
        }
    }

    public Map<Integer, Integer> getQuantities() {
        return quantities;
    }

    public void setQuantities(Map<Integer, Integer> quantities) {
        this.quantities = quantities;
    }

    public BigDecimal getInitialSaldo() {
        return initialSaldo;
    }

    public void setInitialSaldo(BigDecimal initialSaldo) {
        this.initialSaldo = initialSaldo;
    }
}

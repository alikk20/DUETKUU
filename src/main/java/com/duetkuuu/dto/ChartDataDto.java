package com.duetkuuu.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ChartDataDto {

    private List<String> labels = new ArrayList<>();
    private List<BigDecimal> incomes = new ArrayList<>();
    private List<BigDecimal> expenses = new ArrayList<>();

    public List<String> getLabels() {
        return labels;
    }

    public void setLabels(List<String> labels) {
        this.labels = labels;
    }

    public List<BigDecimal> getIncomes() {
        return incomes;
    }

    public void setIncomes(List<BigDecimal> incomes) {
        this.incomes = incomes;
    }

    public List<BigDecimal> getExpenses() {
        return expenses;
    }

    public void setExpenses(List<BigDecimal> expenses) {
        this.expenses = expenses;
    }
}

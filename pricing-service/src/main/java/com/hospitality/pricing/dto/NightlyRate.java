package com.hospitality.pricing.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** One night of the stay, with the reasons its price differs from the base rate. */
public class NightlyRate {

    private LocalDate date;
    private BigDecimal amount;
    private List<String> appliedRules;

    public NightlyRate(LocalDate date, BigDecimal amount, List<String> appliedRules) {
        this.date = date;
        this.amount = amount;
        this.appliedRules = appliedRules;
    }

    public LocalDate getDate() { return date; }
    public BigDecimal getAmount() { return amount; }
    public List<String> getAppliedRules() { return appliedRules; }
}

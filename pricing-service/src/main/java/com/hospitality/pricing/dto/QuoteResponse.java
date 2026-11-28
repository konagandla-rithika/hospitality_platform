package com.hospitality.pricing.dto;

import java.math.BigDecimal;
import java.util.List;

public class QuoteResponse {

    private String roomType;
    private int nights;
    private BigDecimal basePricePerNight;
    private BigDecimal averagePricePerNight;
    private BigDecimal subtotal;
    private BigDecimal tax;
    private BigDecimal total;
    private List<NightlyRate> breakdown;

    public QuoteResponse(String roomType, int nights, BigDecimal basePricePerNight,
                         BigDecimal averagePricePerNight, BigDecimal subtotal,
                         BigDecimal tax, BigDecimal total, List<NightlyRate> breakdown) {
        this.roomType = roomType;
        this.nights = nights;
        this.basePricePerNight = basePricePerNight;
        this.averagePricePerNight = averagePricePerNight;
        this.subtotal = subtotal;
        this.tax = tax;
        this.total = total;
        this.breakdown = breakdown;
    }

    public String getRoomType() { return roomType; }
    public int getNights() { return nights; }
    public BigDecimal getBasePricePerNight() { return basePricePerNight; }
    public BigDecimal getAveragePricePerNight() { return averagePricePerNight; }
    public BigDecimal getSubtotal() { return subtotal; }
    public BigDecimal getTax() { return tax; }
    public BigDecimal getTotal() { return total; }
    public List<NightlyRate> getBreakdown() { return breakdown; }
}

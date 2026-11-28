package com.hospitality.pricing.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Externalised pricing rules, so tariffs change without a code change. */
@ConfigurationProperties(prefix = "pricing")
public class PricingProperties {

    private double weekendMultiplier = 1.15;
    private double lastMinuteMultiplier = 1.10;
    private int lastMinuteDays = 3;
    private double earlyBirdMultiplier = 0.92;
    private int earlyBirdDays = 30;
    private double peakSeasonMultiplier = 1.20;
    private List<Integer> peakMonths = List.of(4, 5, 6, 12);
    private double longStayMultiplier = 0.90;
    private int longStayNights = 7;
    private double highOccupancyThreshold = 0.80;
    private double highOccupancyMultiplier = 1.25;
    private double lowOccupancyThreshold = 0.35;
    private double lowOccupancyMultiplier = 0.88;
    private double taxRate = 0.12;
    /** Hard floor and ceiling as a fraction of base price, so rules cannot compound absurdly. */
    private double minMultiplier = 0.70;
    private double maxMultiplier = 2.00;

    public double getWeekendMultiplier() { return weekendMultiplier; }
    public void setWeekendMultiplier(double v) { this.weekendMultiplier = v; }

    public double getLastMinuteMultiplier() { return lastMinuteMultiplier; }
    public void setLastMinuteMultiplier(double v) { this.lastMinuteMultiplier = v; }

    public int getLastMinuteDays() { return lastMinuteDays; }
    public void setLastMinuteDays(int v) { this.lastMinuteDays = v; }

    public double getEarlyBirdMultiplier() { return earlyBirdMultiplier; }
    public void setEarlyBirdMultiplier(double v) { this.earlyBirdMultiplier = v; }

    public int getEarlyBirdDays() { return earlyBirdDays; }
    public void setEarlyBirdDays(int v) { this.earlyBirdDays = v; }

    public double getPeakSeasonMultiplier() { return peakSeasonMultiplier; }
    public void setPeakSeasonMultiplier(double v) { this.peakSeasonMultiplier = v; }

    public List<Integer> getPeakMonths() { return peakMonths; }
    public void setPeakMonths(List<Integer> v) { this.peakMonths = v; }

    public double getLongStayMultiplier() { return longStayMultiplier; }
    public void setLongStayMultiplier(double v) { this.longStayMultiplier = v; }

    public int getLongStayNights() { return longStayNights; }
    public void setLongStayNights(int v) { this.longStayNights = v; }

    public double getHighOccupancyThreshold() { return highOccupancyThreshold; }
    public void setHighOccupancyThreshold(double v) { this.highOccupancyThreshold = v; }

    public double getHighOccupancyMultiplier() { return highOccupancyMultiplier; }
    public void setHighOccupancyMultiplier(double v) { this.highOccupancyMultiplier = v; }

    public double getLowOccupancyThreshold() { return lowOccupancyThreshold; }
    public void setLowOccupancyThreshold(double v) { this.lowOccupancyThreshold = v; }

    public double getLowOccupancyMultiplier() { return lowOccupancyMultiplier; }
    public void setLowOccupancyMultiplier(double v) { this.lowOccupancyMultiplier = v; }

    public double getTaxRate() { return taxRate; }
    public void setTaxRate(double v) { this.taxRate = v; }

    public double getMinMultiplier() { return minMultiplier; }
    public void setMinMultiplier(double v) { this.minMultiplier = v; }

    public double getMaxMultiplier() { return maxMultiplier; }
    public void setMaxMultiplier(double v) { this.maxMultiplier = v; }
}

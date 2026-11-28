package com.hospitality.pricing.service;

import com.hospitality.pricing.config.PricingProperties;
import com.hospitality.pricing.dto.NightlyRate;
import com.hospitality.pricing.dto.QuoteRequest;
import com.hospitality.pricing.dto.QuoteResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Prices each night independently, then sums. Pricing per night (rather than a
 * single multiplier on the whole stay) is what makes a weekend inside a weekday
 * stay cost more without distorting the rest of the booking.
 */
@Service
public class PricingEngine {

    private final PricingProperties rules;

    public PricingEngine(PricingProperties rules) {
        this.rules = rules;
    }

    public QuoteResponse quote(QuoteRequest request) {
        validate(request);

        long nights = ChronoUnit.DAYS.between(request.getCheckIn(), request.getCheckOut());
        double occupancy = clamp(request.getOccupancyRate(), 0d, 1d);
        long leadDays = ChronoUnit.DAYS.between(LocalDate.now(), request.getCheckIn());

        List<NightlyRate> breakdown = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;

        for (long i = 0; i < nights; i++) {
            LocalDate night = request.getCheckIn().plusDays(i);
            List<String> applied = new ArrayList<>();
            double multiplier = 1.0;

            if (isWeekend(night)) {
                multiplier *= rules.getWeekendMultiplier();
                applied.add("WEEKEND");
            }
            if (rules.getPeakMonths().contains(night.getMonthValue())) {
                multiplier *= rules.getPeakSeasonMultiplier();
                applied.add("PEAK_SEASON");
            }
            if (occupancy >= rules.getHighOccupancyThreshold()) {
                multiplier *= rules.getHighOccupancyMultiplier();
                applied.add("HIGH_DEMAND");
            } else if (occupancy <= rules.getLowOccupancyThreshold()) {
                multiplier *= rules.getLowOccupancyMultiplier();
                applied.add("LOW_DEMAND");
            }
            if (leadDays >= 0 && leadDays <= rules.getLastMinuteDays()) {
                multiplier *= rules.getLastMinuteMultiplier();
                applied.add("LAST_MINUTE");
            } else if (leadDays >= rules.getEarlyBirdDays()) {
                multiplier *= rules.getEarlyBirdMultiplier();
                applied.add("EARLY_BIRD");
            }
            if (nights >= rules.getLongStayNights()) {
                multiplier *= rules.getLongStayMultiplier();
                applied.add("LONG_STAY");
            }

            multiplier = clamp(multiplier, rules.getMinMultiplier(), rules.getMaxMultiplier());
            if (applied.isEmpty()) {
                applied.add("BASE_RATE");
            }

            BigDecimal amount = request.getBasePrice()
                    .multiply(BigDecimal.valueOf(multiplier))
                    .setScale(2, RoundingMode.HALF_UP);
            breakdown.add(new NightlyRate(night, amount, applied));
            subtotal = subtotal.add(amount);
        }

        BigDecimal tax = subtotal.multiply(BigDecimal.valueOf(rules.getTaxRate()))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(tax);
        BigDecimal average = subtotal.divide(BigDecimal.valueOf(nights), 2, RoundingMode.HALF_UP);

        return new QuoteResponse(request.getRoomType(), (int) nights, request.getBasePrice(),
                average, subtotal, tax, total, breakdown);
    }

    private void validate(QuoteRequest request) {
        if (!request.getCheckOut().isAfter(request.getCheckIn())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "checkOut must be strictly after checkIn");
        }
        if (ChronoUnit.DAYS.between(request.getCheckIn(), request.getCheckOut()) > 365) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Stay cannot exceed 365 nights");
        }
    }

    private boolean isWeekend(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day == DayOfWeek.FRIDAY || day == DayOfWeek.SATURDAY;
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}

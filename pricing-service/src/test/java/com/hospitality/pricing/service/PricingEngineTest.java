package com.hospitality.pricing.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hospitality.pricing.config.PricingProperties;
import com.hospitality.pricing.dto.QuoteRequest;
import com.hospitality.pricing.dto.QuoteResponse;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class PricingEngineTest {

    private PricingEngine engine;

    @BeforeEach
    void setUp() {
        engine = new PricingEngine(new PricingProperties());
    }

    private QuoteRequest request(LocalDate checkIn, LocalDate checkOut, double occupancy) {
        QuoteRequest request = new QuoteRequest();
        request.setRoomType("DOUBLE");
        request.setBasePrice(new BigDecimal("3000.00"));
        request.setCheckIn(checkIn);
        request.setCheckOut(checkOut);
        request.setOccupancyRate(occupancy);
        return request;
    }

    @Test
    void breakdownHasOneEntryPerNightAndTotalsAddUp() {
        LocalDate monday = LocalDate.now().plusDays(10).with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        QuoteResponse quote = engine.quote(request(monday, monday.plusDays(3), 0.5));

        assertEquals(3, quote.getNights());
        assertEquals(3, quote.getBreakdown().size());
        assertEquals(quote.getSubtotal().add(quote.getTax()), quote.getTotal());
    }

    @Test
    void weekendNightCostsMoreThanWeekdayNight() {
        LocalDate thursday = LocalDate.now().plusDays(10).with(TemporalAdjusters.next(DayOfWeek.THURSDAY));
        QuoteResponse quote = engine.quote(request(thursday, thursday.plusDays(2), 0.5));

        BigDecimal thursdayNight = quote.getBreakdown().get(0).getAmount();
        BigDecimal fridayNight = quote.getBreakdown().get(1).getAmount();
        assertTrue(fridayNight.compareTo(thursdayNight) > 0,
                "Friday should be priced above Thursday");
    }

    @Test
    void highDemandRaisesPriceAboveLowDemand() {
        LocalDate monday = LocalDate.now().plusDays(10).with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        BigDecimal busy = engine.quote(request(monday, monday.plusDays(1), 0.95)).getSubtotal();
        BigDecimal quiet = engine.quote(request(monday, monday.plusDays(1), 0.10)).getSubtotal();
        assertTrue(busy.compareTo(quiet) > 0);
    }

    @Test
    void priceNeverEscapesTheConfiguredBounds() {
        PricingProperties rules = new PricingProperties();
        LocalDate peakFriday = LocalDate.now().plusDays(1).with(TemporalAdjusters.next(DayOfWeek.FRIDAY));
        QuoteResponse quote = engine.quote(request(peakFriday, peakFriday.plusDays(1), 1.0));

        BigDecimal base = new BigDecimal("3000.00");
        BigDecimal night = quote.getBreakdown().get(0).getAmount();
        assertTrue(night.compareTo(base.multiply(BigDecimal.valueOf(rules.getMaxMultiplier()))) <= 0);
        assertTrue(night.compareTo(base.multiply(BigDecimal.valueOf(rules.getMinMultiplier()))) >= 0);
    }

    @Test
    void checkOutOnOrBeforeCheckInIsRejected() {
        LocalDate day = LocalDate.now().plusDays(5);
        assertThrows(ResponseStatusException.class, () -> engine.quote(request(day, day, 0.5)));
        assertThrows(ResponseStatusException.class, () -> engine.quote(request(day, day.minusDays(1), 0.5)));
    }
}

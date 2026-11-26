package com.thomascook.hotelbooking.service;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class PricingServiceTest {
    private final PricingService pricing = new PricingService();

    @Test
    void nights_excludeCheckoutDay() {
        assertEquals(3, pricing.nightsBetween(
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 13)));
    }

    @Test
    void total_isPriceTimesNights() {
        assertEquals(new BigDecimal("28500.00"), pricing.totalAmount(
                new BigDecimal("9500"), LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 13)));
    }

    @Test
    void sameDayStay_isRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                pricing.nightsBetween(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 10)));
    }

    @Test
    void checkoutBeforeCheckin_isRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                pricing.nightsBetween(LocalDate.of(2026, 12, 13), LocalDate.of(2026, 12, 10)));
    }
}

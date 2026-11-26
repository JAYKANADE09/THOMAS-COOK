package com.thomascook.hotelbooking.service;

import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Service
public class PricingService {
    /** Nights = calendar days between check-in and check-out (check-out day excluded). */
    public int nightsBetween(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException("Check-out must be after check-in.");
        }
        return (int) ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    /** Total is always computed on the backend; the frontend never prices a booking.
     *  Money is always returned at 2 decimal places. */
    public BigDecimal totalAmount(BigDecimal pricePerNight, LocalDate checkIn, LocalDate checkOut) {
        return pricePerNight.multiply(BigDecimal.valueOf(nightsBetween(checkIn, checkOut)))
                .setScale(2, java.math.RoundingMode.HALF_UP);
    }
}

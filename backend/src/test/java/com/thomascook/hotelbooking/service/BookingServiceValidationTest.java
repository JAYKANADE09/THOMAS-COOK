package com.thomascook.hotelbooking.service;

import com.thomascook.hotelbooking.dto.CreateBookingRequest;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class BookingServiceValidationTest {
    @Test
    void pastCheckin_isRejected() {
        assertThrows(IllegalArgumentException.class, () -> BookingService.validateDates(
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(2)));
    }

    @Test
    void checkoutOnCheckinDay_isRejected() {
        LocalDate d = LocalDate.now().plusDays(5);
        assertThrows(IllegalArgumentException.class, () -> BookingService.validateDates(d, d));
    }

    @Test
    void futureStay_passesValidation() {
        assertDoesNotThrow(() -> BookingService.validateDates(
                LocalDate.now().plusDays(5), LocalDate.now().plusDays(8)));
    }

    @Test
    void requestRecord_carriesGuestAndDates() {
        var req = new CreateBookingRequest(1L, 1L, "Asha", "asha@example.com",
                LocalDate.now().plusDays(5), LocalDate.now().plusDays(7));
        assertEquals("asha@example.com", req.guestEmail());
        assertEquals(1L, req.roomCategoryId());
    }
}

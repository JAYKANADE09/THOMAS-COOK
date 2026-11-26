package com.thomascook.hotelbooking.service;

import com.thomascook.hotelbooking.model.*;
import com.thomascook.hotelbooking.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression tests for the "only the first room category was checked" bug:
 * categories are independent, back-to-back stays do not overlap, and a
 * cancellation releases the room.
 */
@SpringBootTest
class AvailabilityServiceTest {
    @Autowired HotelRepository hotels;
    @Autowired RoomCategoryRepository categories;
    @Autowired BookingRepository bookings;
    @Autowired AvailabilityService availability;
    @Autowired BookingService bookingService;

    private RoomCategory category(String name, int rooms, BigDecimal price) {
        Hotel h = new Hotel();
        h.setName("Test Hotel " + name); h.setLocation("Test City");
        h.setDescription("d"); h.setStarRating(3);
        hotels.save(h);
        RoomCategory c = new RoomCategory();
        c.setHotel(h); c.setName(name); c.setPricePerNight(price);
        c.setTotalRooms(rooms); c.setMaxGuests(2);
        return categories.save(c);
    }

    private void book(RoomCategory c, LocalDate in, LocalDate out) {
        Booking b = new Booking();
        b.setReference("TC-TEST-" + c.getId() + "-" + in);
        b.setRoomCategory(c); b.setGuestName("Test"); b.setGuestEmail("t@example.com");
        b.setCheckIn(in); b.setCheckOut(out); b.setNights(2);
        b.setTotalAmount(new BigDecimal("100")); b.setStatus(BookingStatus.CONFIRMED);
        bookings.save(b);
    }

    @Test
    void secondCategory_isCheckedIndependently() {
        // ONE hotel, TWO categories - the exact shape the old code got wrong
        // (it only ever checked the first category).
        Hotel h = new Hotel();
        h.setName("Two Category Hotel"); h.setLocation("Test City");
        h.setDescription("d"); h.setStarRating(3);
        hotels.save(h);
        RoomCategory first = new RoomCategory();
        first.setHotel(h); first.setName("Standard");
        first.setPricePerNight(new BigDecimal("1000")); first.setTotalRooms(1); first.setMaxGuests(2);
        categories.save(first);
        RoomCategory second = new RoomCategory();
        second.setHotel(h); second.setName("Suite");
        second.setPricePerNight(new BigDecimal("2000")); second.setTotalRooms(1); second.setMaxGuests(2);
        categories.save(second);
        // Book the ONLY room of the first category.
        LocalDate in = LocalDate.now().plusDays(10), out = LocalDate.now().plusDays(12);
        book(first, in, out);
        assertEquals(0, availability.availableRooms(first, in, out));
        assertEquals(1, availability.availableRooms(second, in, out));
        // And the hotel-level map reports BOTH categories, not just the first.
        // (Looked up by id: the map's keys are fresh instances from its own
        // transaction, and RoomCategory uses identity equality.)
        Map<RoomCategory, Integer> map = availability.availabilityForHotel(h.getId(), in, out);
        assertEquals(2, map.size());
        assertEquals(0, map.entrySet().stream()
                .filter(e -> e.getKey().getId().equals(first.getId()))
                .findFirst().orElseThrow().getValue());
        assertEquals(1, map.entrySet().stream()
                .filter(e -> e.getKey().getId().equals(second.getId()))
                .findFirst().orElseThrow().getValue());
    }

    @Test
    void backToBackStays_doNotOverlap() {
        RoomCategory c = category("Standard", 1, new BigDecimal("1000"));
        LocalDate in = LocalDate.now().plusDays(10), out = LocalDate.now().plusDays(12);
        book(c, in, out);
        // New guest checks in on the day the previous guest checks out.
        assertEquals(1, availability.availableRooms(c, out, out.plusDays(2)));
        assertEquals(0, availability.availableRooms(c, in.plusDays(1), out.plusDays(1)));
    }

    @Test
    void cancellation_releasesTheRoom() {
        RoomCategory c = category("Standard", 1, new BigDecimal("1000"));
        LocalDate in = LocalDate.now().plusDays(10), out = LocalDate.now().plusDays(12);
        Booking b = new Booking();
        b.setReference("TC-CANCEL-1"); b.setRoomCategory(c);
        b.setGuestName("T"); b.setGuestEmail("t@example.com");
        b.setCheckIn(in); b.setCheckOut(out); b.setNights(2);
        b.setTotalAmount(new BigDecimal("100")); b.setStatus(BookingStatus.CONFIRMED);
        bookings.save(b);
        assertEquals(0, availability.availableRooms(c, in, out));
        b.setStatus(BookingStatus.CANCELLED);
        bookings.save(b);
        assertEquals(1, availability.availableRooms(c, in, out));
    }
}

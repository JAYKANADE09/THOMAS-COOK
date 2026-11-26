package com.thomascook.hotelbooking.service;

import com.thomascook.hotelbooking.dto.CreateBookingRequest;
import com.thomascook.hotelbooking.exception.ConflictException;
import com.thomascook.hotelbooking.model.*;
import com.thomascook.hotelbooking.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test against REAL MySQL (Testcontainers). Ten threads race
 * for the last room of one category; exactly one booking must succeed.
 * Requires Docker. It is an *IT (not run by `mvn test` / Surefire) so a
 * machine without Docker can still run the unit suite; run it with
 * `mvn verify` where Docker is available.
 */
@Testcontainers
@SpringBootTest
class BookingConcurrencyIT {
    @Container
    @ServiceConnection
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("hotel_booking")
            .withUsername("hotel_user")
            .withPassword("hotel_pass");

    @Autowired BookingService bookingService;
    @Autowired HotelRepository hotels;
    @Autowired RoomCategoryRepository categories;
    @Autowired BookingRepository bookings;

    @Test
    void tenConcurrentBookingsForLastRoom_onlyOneSucceeds() throws Exception {
        Hotel h = new Hotel();
        h.setName("Race Hotel"); h.setLocation("X"); h.setDescription("d"); h.setStarRating(3);
        hotels.save(h);
        RoomCategory c = new RoomCategory();
        c.setHotel(h); c.setName("Single Room"); c.setPricePerNight(new BigDecimal("1000"));
        c.setTotalRooms(1); c.setMaxGuests(2);
        categories.save(c);
        LocalDate in = LocalDate.now().plusDays(20), out = in.plusDays(2);

        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            final int n = i;
            results.add(pool.submit(() -> {
                ready.countDown();
                go.await(10, TimeUnit.SECONDS);
                try {
                    bookingService.createBooking(new CreateBookingRequest(
                            h.getId(), c.getId(), "Guest " + n,
                            "guest" + n + "@example.com", in, out));
                    return true;
                } catch (ConflictException e) {
                    return false; // expected for every loser
                }
            }));
        }
        ready.await(10, TimeUnit.SECONDS);
        go.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS));
        long successes = results.stream().filter(f -> {
            try { return f.get(); } catch (Exception e) { return false; }
        }).count();
        assertEquals(1, successes, "Exactly one concurrent booking must win the last room");
        assertEquals(1, bookings.count());
    }
}

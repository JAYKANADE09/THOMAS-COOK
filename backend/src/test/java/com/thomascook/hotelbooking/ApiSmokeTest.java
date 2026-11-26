package com.thomascook.hotelbooking;

import com.thomascook.hotelbooking.model.*;
import com.thomascook.hotelbooking.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

/**
 * End-to-end API smoke test through MockMvc (controllers + validation +
 * error shape + booking/cancel flow). Runs on H2; the same booking path
 * is verified against real MySQL by BookingConcurrencyIT.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiSmokeTest {
    @Autowired MockMvc mvc;
    @Autowired HotelRepository hotels;
    @Autowired RoomCategoryRepository categories;
    @Autowired BookingRepository bookings;

    private Long hotelId;
    private Long categoryId;
    private final LocalDate in = LocalDate.now().plusDays(30);
    private final LocalDate out = LocalDate.now().plusDays(32);

    @BeforeEach
    void seed() {
        bookings.deleteAll();
        categories.deleteAll();
        hotels.deleteAll();
        Hotel h = new Hotel();
        h.setName("Smoke Hotel"); h.setLocation("Goa");
        h.setDescription("d"); h.setStarRating(4);
        hotels.save(h);
        hotelId = h.getId();
        RoomCategory c = new RoomCategory();
        c.setHotel(h); c.setName("Standard");
        c.setPricePerNight(new BigDecimal("5000")); c.setTotalRooms(1); c.setMaxGuests(2);
        categories.save(c);
        categoryId = c.getId();
    }

    @Test
    void fullFlow_listBookRetrieveCancel() throws Exception {
        mvc.perform(get("/api/hotels").param("location", "Goa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Smoke Hotel"));

        mvc.perform(get("/api/bookings/quote")
                        .param("roomCategoryId", categoryId.toString())
                        .param("checkIn", in.toString()).param("checkOut", out.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nights").value(2))
                .andExpect(jsonPath("$.totalAmount").value(10000.00));

        String body = """
                {"hotelId":%d,"roomCategoryId":%d,"guestName":"Asha","guestEmail":"asha@example.com","checkIn":"%s","checkOut":"%s"}
                """.formatted(hotelId, categoryId, in, out);
        String response = mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reference", startsWith("TC-")))
                .andExpect(jsonPath("$.totalAmount").value(10000.00))
                .andReturn().getResponse().getContentAsString();
        String reference = response.split("\"reference\":\"")[1].split("\"")[0];

        // Second booking for the same single room and dates -> 409.
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("No rooms left")));

        mvc.perform(get("/api/bookings/" + reference).param("email", "asha@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        mvc.perform(post("/api/bookings/" + reference + "/cancel").param("email", "asha@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // After cancellation the room is free again: rebooking succeeds.
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void pastCheckin_is400WithConsistentErrorShape() throws Exception {
        String body = """
                {"hotelId":%d,"roomCategoryId":%d,"guestName":"Asha","guestEmail":"asha@example.com","checkIn":"%s","checkOut":"%s"}
                """.formatted(hotelId, categoryId,
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(1));
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message", containsString("past")));
    }

    @Test
    void badEmail_is400WithFieldErrors() throws Exception {
        String body = """
                {"hotelId":%d,"roomCategoryId":%d,"guestName":"Asha","guestEmail":"not-an-email","checkIn":"%s","checkOut":"%s"}
                """.formatted(hotelId, categoryId, in, out);
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.guestEmail").exists());
    }
}

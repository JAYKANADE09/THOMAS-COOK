package com.thomascook.hotelbooking.controller;

import com.thomascook.hotelbooking.dto.FlexibleDateOption;
import com.thomascook.hotelbooking.dto.HotelResponse;
import com.thomascook.hotelbooking.dto.UpdateHotelRequest;
import com.thomascook.hotelbooking.service.FlexibleDatesService;
import com.thomascook.hotelbooking.service.HotelService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/hotels")
public class HotelController {
    private final HotelService hotels;
    private final FlexibleDatesService flexibleDates;

    public HotelController(HotelService hotels, FlexibleDatesService flexibleDates) {
        this.hotels = hotels;
        this.flexibleDates = flexibleDates;
    }

    @GetMapping
    public List<HotelResponse> search(@RequestParam(required = false) String location) {
        return hotels.search(location);
    }

    @GetMapping("/{id}")
    public HotelResponse getHotel(@PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut) {
        if (checkIn != null && checkOut != null) return hotels.getHotelWithAvailability(id, checkIn, checkOut);
        return hotels.getHotel(id);
    }

    /** Hotel edit endpoint: exists so the cache-invalidation path is real.
     *  No admin UI is in scope for the assignment; this is the API seam
     *  an admin panel would call, and it evicts the hotel caches. */
    @PutMapping("/{id}")
    public HotelResponse updateHotel(@PathVariable Long id, @RequestBody UpdateHotelRequest req) {
        return hotels.updateHotel(id, req.name(), req.description());
    }

    /** Surprise feature: cheapest nearby dates for the same stay length. */
    @GetMapping("/{id}/flexible-dates")
    public ResponseEntity<List<FlexibleDateOption>> flexibleDates(
            @PathVariable Long id,
            @RequestParam Long roomCategoryId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut) {
        return ResponseEntity.ok(flexibleDates.options(roomCategoryId, checkIn, checkOut));
    }
}

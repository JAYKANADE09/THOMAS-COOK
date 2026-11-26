package com.thomascook.hotelbooking.service;

import com.thomascook.hotelbooking.model.BookingStatus;
import com.thomascook.hotelbooking.model.RoomCategory;
import com.thomascook.hotelbooking.repository.BookingRepository;
import com.thomascook.hotelbooking.repository.RoomCategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class AvailabilityService {
    private final BookingRepository bookings;
    private final RoomCategoryRepository categories;

    public AvailabilityService(BookingRepository bookings, RoomCategoryRepository categories) {
        this.bookings = bookings;
        this.categories = categories;
    }

    public int availableRooms(RoomCategory category, LocalDate checkIn, LocalDate checkOut) {
        long taken = bookings.countOverlappingConfirmed(
                category.getId(), BookingStatus.CONFIRMED, checkIn, checkOut);
        return Math.max(0, category.getTotalRooms() - (int) taken);
    }

    public boolean isAvailable(RoomCategory category, LocalDate checkIn, LocalDate checkOut) {
        return availableRooms(category, checkIn, checkOut) > 0;
    }

    /**
     * FIX (was: only the first room category of a hotel was checked).
     * Returns availability for EVERY category of the hotel, keyed by
     * category id, in price order. A hotel is bookable if any category > 0.
     */
    public Map<RoomCategory, Integer> availabilityForHotel(Long hotelId,
            LocalDate checkIn, LocalDate checkOut) {
        Map<RoomCategory, Integer> result = new LinkedHashMap<>();
        List<RoomCategory> all = categories.findByHotelIdOrderByPricePerNightAsc(hotelId);
        for (RoomCategory category : all) {
            result.put(category, availableRooms(category, checkIn, checkOut));
        }
        return result;
    }
}

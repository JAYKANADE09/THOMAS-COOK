package com.thomascook.hotelbooking.service;

import com.thomascook.hotelbooking.dto.HotelResponse;
import com.thomascook.hotelbooking.dto.RoomCategoryResponse;
import com.thomascook.hotelbooking.exception.ResourceNotFoundException;
import com.thomascook.hotelbooking.model.Hotel;
import com.thomascook.hotelbooking.repository.HotelRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class HotelService {
    private final HotelRepository hotels;
    private final AvailabilityService availability;

    public HotelService(HotelRepository hotels, AvailabilityService availability) {
        this.hotels = hotels;
        this.availability = availability;
    }

    /**
     * Hotel metadata is cached (10 min, see CacheConfig). Availability is
     * NEVER served from this cache: it is computed per request in
     * toResponse(), and the booking path recounts it under a row lock.
     * Caching availability would let two users both see the last room.
     */
    @Cacheable(value = "hotels", key = "#location == null ? 'all' : 'loc:' + #location.toLowerCase()")
    public List<HotelResponse> search(String location) {
        List<Hotel> found = (location == null || location.isBlank())
                ? hotels.findAllWithCategories()
                : hotels.findByLocationContainingIgnoreCase(location.trim());
        return found.stream().map(h -> toResponse(h, null, null)).toList();
    }

    @Cacheable(value = "hotelById", key = "#id")
    public HotelResponse getHotel(Long id) {
        Hotel hotel = hotels.findByIdWithCategories(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel not found: " + id));
        return toResponse(hotel, null, null);
    }

    public HotelResponse getHotelWithAvailability(Long id, LocalDate checkIn, LocalDate checkOut) {
        Hotel hotel = hotels.findByIdWithCategories(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel not found: " + id));
        return toResponse(hotel, checkIn, checkOut);
    }

    public HotelResponse toResponse(Hotel hotel, LocalDate checkIn, LocalDate checkOut) {
        List<RoomCategoryResponse> cats = hotel.getRoomCategories().stream()
                .map(c -> {
                    Integer available = (checkIn != null && checkOut != null)
                            ? availability.availableRooms(c, checkIn, checkOut) : null;
                    return new RoomCategoryResponse(c.getId(), c.getName(), c.getDescription(),
                            c.getPricePerNight(), c.getTotalRooms(), c.getMaxGuests(), available);
                }).toList();
        return new HotelResponse(hotel.getId(), hotel.getName(), hotel.getLocation(),
                hotel.getDescription(), hotel.getStarRating(), hotel.getImageUrl(),
                hotel.getAmenities(), cats);
    }

    /**
     * FIX (was: no invalidation strategy if hotel data becomes editable).
     * Any hotel edit evicts BOTH caches, so a price/room-count change is
     * visible immediately instead of for the rest of the TTL. There is no
     * admin UI in scope, but the endpoint exists so the invalidation path
     * is real and tested, not just documented.
     */
    @Transactional
    @CacheEvict(value = {"hotels", "hotelById"}, allEntries = true)
    public HotelResponse updateHotel(Long id, String name, String description) {
        Hotel hotel = hotels.findByIdWithCategories(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel not found: " + id));
        if (name != null && !name.isBlank()) hotel.setName(name.trim());
        if (description != null) hotel.setDescription(description);
        hotel.setUpdatedAt(java.time.Instant.now());
        return toResponse(hotels.save(hotel), null, null);
    }
}

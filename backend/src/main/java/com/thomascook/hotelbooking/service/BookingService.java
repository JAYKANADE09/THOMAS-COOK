package com.thomascook.hotelbooking.service;

import com.thomascook.hotelbooking.dto.BookingResponse;
import com.thomascook.hotelbooking.dto.CreateBookingRequest;
import com.thomascook.hotelbooking.exception.ConflictException;
import com.thomascook.hotelbooking.exception.ResourceNotFoundException;
import com.thomascook.hotelbooking.model.Booking;
import com.thomascook.hotelbooking.model.BookingStatus;
import com.thomascook.hotelbooking.model.RoomCategory;
import com.thomascook.hotelbooking.repository.BookingRepository;
import com.thomascook.hotelbooking.repository.RoomCategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;

@Service
public class BookingService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final BookingRepository bookings;
    private final RoomCategoryRepository categories;
    private final PricingService pricing;
    private final AvailabilityService availability;

    public BookingService(BookingRepository bookings, RoomCategoryRepository categories,
                          PricingService pricing, AvailabilityService availability) {
        this.bookings = bookings;
        this.categories = categories;
        this.pricing = pricing;
        this.availability = availability;
    }

    public static void validateDates(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            throw new IllegalArgumentException("Check-in and check-out dates are required.");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Check-in cannot be in the past.");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException("Check-out must be after check-in.");
        }
    }

    /**
     * Concurrency design (fixes the missing concurrent-booking protection):
     * 1. Lock the RoomCategory row FOR UPDATE - concurrent bookings for the
     *    same category serialise here.
     * 2. Recount overlapping CONFIRMED bookings INSIDE the same transaction.
     * 3. Only then insert. A second transaction that waited on the lock
     *    recounts after the first commits and sees 0 rooms left -> 409.
     * The check-then-insert is therefore atomic per category, on real MySQL
     * (verified by BookingConcurrencyIT against a Testcontainers MySQL).
     */
    @Transactional
    public BookingResponse createBooking(CreateBookingRequest req) {
        validateDates(req.checkIn(), req.checkOut());
        RoomCategory category = categories.findByIdWithLock(req.roomCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Room category not found: " + req.roomCategoryId()));
        if (!category.getHotel().getId().equals(req.hotelId())) {
            throw new IllegalArgumentException("Room category does not belong to the selected hotel.");
        }
        if (availability.availableRooms(category, req.checkIn(), req.checkOut()) <= 0) {
            throw new ConflictException(
                    "No rooms left in '" + category.getName() + "' for the selected dates.");
        }
        int nights = pricing.nightsBetween(req.checkIn(), req.checkOut());
        BigDecimal total = pricing.totalAmount(category.getPricePerNight(), req.checkIn(), req.checkOut());
        Booking booking = new Booking();
        booking.setReference(generateReference());
        booking.setRoomCategory(category);
        booking.setGuestName(req.guestName().trim());
        booking.setGuestEmail(req.guestEmail().trim().toLowerCase());
        booking.setCheckIn(req.checkIn());
        booking.setCheckOut(req.checkOut());
        booking.setNights(nights);
        booking.setTotalAmount(total);
        booking.setStatus(BookingStatus.CONFIRMED);
        return toResponse(bookings.save(booking));
    }

    @Transactional(readOnly = true)
    public BookingResponse getBooking(String reference, String email) {
        Booking booking = bookings.findByReferenceAndGuestEmailIgnoreCase(reference, email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No booking found for that reference and email."));
        return toResponse(booking);
    }

    /** Cancelling flips status to CANCELLED; the overlap query only counts
     *  CONFIRMED bookings, so the room is released immediately. */
    @Transactional
    public BookingResponse cancelBooking(String reference, String email) {
        Booking booking = bookings.findByReferenceAndGuestEmailIgnoreCase(reference, email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No booking found for that reference and email."));
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ConflictException("This booking is already cancelled.");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        return toResponse(bookings.save(booking));
    }

    @Transactional(readOnly = true)
    public BookingResponse quote(Long categoryId, LocalDate checkIn, LocalDate checkOut) {
        validateDates(checkIn, checkOut);
        RoomCategory category = categories.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Room category not found: " + categoryId));
        int nights = pricing.nightsBetween(checkIn, checkOut);
        BigDecimal total = pricing.totalAmount(category.getPricePerNight(), checkIn, checkOut);
        int available = availability.availableRooms(category, checkIn, checkOut);
        return new BookingResponse(null, null, category.getHotel().getId(), category.getId(),
                category.getName(), null, null, checkIn, checkOut, nights, total,
                available > 0 ? BookingStatus.CONFIRMED : null, null, available);
    }

    private String generateReference() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder("TC-");
            for (int i = 0; i < 8; i++) sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
            String ref = sb.toString();
            if (!bookings.existsByReference(ref)) return ref;
        }
        throw new IllegalStateException("Could not generate a unique booking reference.");
    }

    public static BookingResponse toResponse(Booking b) {
        return new BookingResponse(b.getId(), b.getReference(),
                b.getRoomCategory().getHotel().getId(), b.getRoomCategory().getId(),
                b.getRoomCategory().getName(), b.getGuestName(), b.getGuestEmail(),
                b.getCheckIn(), b.getCheckOut(), b.getNights(), b.getTotalAmount(),
                b.getStatus(), b.getCreatedAt(), null);
    }
}

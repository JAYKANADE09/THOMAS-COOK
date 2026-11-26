package com.thomascook.hotelbooking.repository;

import com.thomascook.hotelbooking.model.Booking;
import com.thomascook.hotelbooking.model.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    Optional<Booking> findByReferenceAndGuestEmailIgnoreCase(String reference, String guestEmail);
    boolean existsByReference(String reference);

    /**
     * Overlapping CONFIRMED bookings for one category.
     * Half-open interval [checkIn, checkOut): a booking ending on the
     * requested check-in day does NOT block it, and vice versa.
     * Cancelled bookings are excluded, so cancelling releases availability.
     */
    @Query("SELECT COUNT(b) FROM Booking b WHERE b.roomCategory.id = :categoryId"
        + " AND b.status = :status"
        + " AND b.checkIn < :checkOut AND b.checkOut > :checkIn")
    long countOverlappingConfirmed(@Param("categoryId") Long categoryId,
                                   @Param("status") BookingStatus status,
                                   @Param("checkIn") LocalDate checkIn,
                                   @Param("checkOut") LocalDate checkOut);
}

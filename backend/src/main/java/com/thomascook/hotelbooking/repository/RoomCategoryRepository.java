package com.thomascook.hotelbooking.repository;

import com.thomascook.hotelbooking.model.RoomCategory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface RoomCategoryRepository extends JpaRepository<RoomCategory, Long> {
    List<RoomCategory> findByHotelIdOrderByPricePerNightAsc(Long hotelId);

    /**
     * Pessimistic write lock: SELECT ... FOR UPDATE. Two concurrent bookings
     * for the same category serialise here, so the availability recount that
     * follows in the same transaction cannot both see "1 room left".
     * This is the fix for the missing concurrent-booking protection.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT rc FROM RoomCategory rc WHERE rc.id = :id")
    Optional<RoomCategory> findByIdWithLock(@Param("id") Long id);
}

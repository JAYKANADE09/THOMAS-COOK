package com.thomascook.hotelbooking.repository;

import com.thomascook.hotelbooking.model.Hotel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface HotelRepository extends JpaRepository<Hotel, Long> {
    List<Hotel> findByLocationContainingIgnoreCase(String location);

    /** Fetch categories in the same query so list/detail pages do not N+1. */
    @Query("SELECT DISTINCT h FROM Hotel h LEFT JOIN FETCH h.roomCategories WHERE h.id = :id")
    java.util.Optional<Hotel> findByIdWithCategories(@Param("id") Long id);

    @Query("SELECT DISTINCT h FROM Hotel h LEFT JOIN FETCH h.roomCategories")
    List<Hotel> findAllWithCategories();
}

package com.thomascook.hotelbooking.service;

import com.thomascook.hotelbooking.model.Hotel;
import com.thomascook.hotelbooking.repository.HotelRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import static org.junit.jupiter.api.Assertions.*;

/** Cache invalidation: after an edit, the cached hotel list must not
 *  keep serving the old name. */
@SpringBootTest
class HotelCacheEvictionTest {
    @Autowired HotelService hotels;
    @Autowired HotelRepository repo;
    @Autowired CacheManager cacheManager;

    @Test
    void updateHotel_evictsCachedList() {
        Hotel h = new Hotel();
        h.setName("Old Name"); h.setLocation("X"); h.setDescription("d"); h.setStarRating(3);
        repo.save(h);
        assertEquals("Old Name", hotels.search(null).stream()
                .filter(x -> x.id().equals(h.getId())).findFirst().orElseThrow().name());
        assertNotNull(cacheManager.getCache("hotels"));
        hotels.updateHotel(h.getId(), "New Name", "d");
        assertEquals("New Name", hotels.search(null).stream()
                .filter(x -> x.id().equals(h.getId())).findFirst().orElseThrow().name());
    }
}

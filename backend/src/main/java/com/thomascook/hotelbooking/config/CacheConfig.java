package com.thomascook.hotelbooking.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.concurrent.TimeUnit;

/**
 * Cache policy (fixes the "no invalidation strategy" finding):
 * - "hotels" / "hotelById": hotel metadata only, 10-minute TTL.
 * - Availability is NOT cached anywhere (see HotelService): it changes
 *   with every booking and must be counted live, under a lock, at
 *   booking time. A stale availability cache is how double-bookings happen.
 * - Every hotel edit evicts both caches (HotelService.updateHotel).
 */
@Configuration
public class CacheConfig {
    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager("hotels", "hotelById");
        manager.setCaffeine(Caffeine.newBuilder()
                .expireAfterWrite(10, TimeUnit.MINUTES)
                .maximumSize(500));
        return manager;
    }
}

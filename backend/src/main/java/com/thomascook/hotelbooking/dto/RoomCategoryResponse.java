package com.thomascook.hotelbooking.dto;

import java.math.BigDecimal;

/** availableRooms is null when no dates were requested; otherwise it is the
 *  live count for the requested stay, for THIS category (not the hotel's
 *  first category). */
public record RoomCategoryResponse(Long id, String name, String description,
                                   BigDecimal pricePerNight, Integer totalRooms,
                                   Integer maxGuests, Integer availableRooms) {}

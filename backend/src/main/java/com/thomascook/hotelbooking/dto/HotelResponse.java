package com.thomascook.hotelbooking.dto;

import java.math.BigDecimal;
import java.util.List;

public record HotelResponse(Long id, String name, String location, String description,
                            Integer starRating, String imageUrl, List<String> amenities,
                            List<RoomCategoryResponse> roomCategories) {}

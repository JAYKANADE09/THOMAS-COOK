package com.thomascook.hotelbooking.dto;

import com.thomascook.hotelbooking.model.BookingStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record BookingResponse(Long id, String reference, Long hotelId, Long roomCategoryId,
                              String roomCategoryName, String guestName, String guestEmail,
                              LocalDate checkIn, LocalDate checkOut, Integer nights,
                              BigDecimal totalAmount, BookingStatus status,
                              Instant createdAt, Integer availableRooms) {}

package com.thomascook.hotelbooking.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record CreateBookingRequest(
        @NotNull Long hotelId,
        @NotNull Long roomCategoryId,
        @NotBlank(message = "Guest name is required") @Size(max = 100) String guestName,
        @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address") String guestEmail,
        @NotNull(message = "Check-in date is required") LocalDate checkIn,
        @NotNull(message = "Check-out date is required") LocalDate checkOut) {}

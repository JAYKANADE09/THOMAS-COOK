package com.thomascook.hotelbooking.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FlexibleDateOption(LocalDate checkIn, LocalDate checkOut, int nights,
                                 BigDecimal totalAmount, boolean available, int availableRooms,
                                 boolean isRequestedDates, boolean isCheapest) {}

package com.thomascook.hotelbooking.service;

import com.thomascook.hotelbooking.dto.FlexibleDateOption;
import com.thomascook.hotelbooking.model.RoomCategory;
import com.thomascook.hotelbooking.repository.RoomCategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Surprise feature: "Flexible dates, cheapest stay".
 * Same stay length, check-in shifted -3..+3 days. Each option shows its
 * total price and whether a room is actually free, so a traveller who can
 * move by a day or two can see the cheapest workable dates instead of
 * guessing. The cheapest AVAILABLE option is flagged.
 */
@Service
@Transactional(readOnly = true)
public class FlexibleDatesService {
    private final RoomCategoryRepository categories;
    private final PricingService pricing;
    private final AvailabilityService availability;

    public FlexibleDatesService(RoomCategoryRepository categories, PricingService pricing,
                                AvailabilityService availability) {
        this.categories = categories;
        this.pricing = pricing;
        this.availability = availability;
    }

    public List<FlexibleDateOption> options(Long categoryId, LocalDate checkIn, LocalDate checkOut) {
        BookingService.validateDates(checkIn, checkOut);
        RoomCategory category = categories.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Room category not found: " + categoryId));
        int nights = pricing.nightsBetween(checkIn, checkOut);
        List<FlexibleDateOption> options = new ArrayList<>();
        for (int shift = -3; shift <= 3; shift++) {
            LocalDate start = checkIn.plusDays(shift);
            if (start.isBefore(LocalDate.now())) continue;
            LocalDate end = start.plusDays(nights);
            BigDecimal total = pricing.totalAmount(category.getPricePerNight(), start, end);
            int free = availability.availableRooms(category, start, end);
            options.add(new FlexibleDateOption(start, end, nights, total, free > 0, free, shift == 0, false));
        }
        options.stream()
                .filter(FlexibleDateOption::available)
                .min(Comparator.comparing(FlexibleDateOption::totalAmount))
                .ifPresent(cheapest -> {
                    int i = options.indexOf(cheapest);
                    options.set(i, new FlexibleDateOption(cheapest.checkIn(), cheapest.checkOut(),
                            cheapest.nights(), cheapest.totalAmount(), true, cheapest.availableRooms(),
                            cheapest.isRequestedDates(), true));
                });
        return options;
    }
}

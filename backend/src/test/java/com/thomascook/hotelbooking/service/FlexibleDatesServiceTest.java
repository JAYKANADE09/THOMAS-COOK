package com.thomascook.hotelbooking.service;

import com.thomascook.hotelbooking.dto.FlexibleDateOption;
import com.thomascook.hotelbooking.model.*;
import com.thomascook.hotelbooking.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class FlexibleDatesServiceTest {
    @Autowired HotelRepository hotels;
    @Autowired RoomCategoryRepository categories;
    @Autowired FlexibleDatesService flexible;

    @Test
    void options_coverRequestedDates_andFlagCheapest() {
        Hotel h = new Hotel();
        h.setName("Flex Hotel"); h.setLocation("X"); h.setDescription("d"); h.setStarRating(3);
        hotels.save(h);
        RoomCategory c = new RoomCategory();
        c.setHotel(h); c.setName("Standard"); c.setPricePerNight(new BigDecimal("1000"));
        c.setTotalRooms(5); c.setMaxGuests(2);
        categories.save(c);
        LocalDate in = LocalDate.now().plusDays(10), out = in.plusDays(2);
        List<FlexibleDateOption> opts = flexible.options(c.getId(), in, out);
        assertTrue(opts.stream().anyMatch(FlexibleDateOption::isRequestedDates));
        assertEquals(1, opts.stream().filter(FlexibleDateOption::isCheapest).count());
        assertTrue(opts.stream().allMatch(o -> o.nights() == 2));
        assertTrue(opts.stream().allMatch(FlexibleDateOption::available));
    }
}

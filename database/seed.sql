USE hotel_booking;
-- Six hotels, each with 2-3 room categories (the multi-category shape the
-- availability fix depends on). Prices are INR per night.
INSERT INTO hotels (id, name, location, description, star_rating) VALUES
(1, 'The Palm Court', 'Mumbai', 'Sea-facing rooms a short walk from Marine Drive, with a rooftop pool and all-day dining.', 5),
(2, 'Casa Goa Beach House', 'Goa', 'Relaxed beach house near Candolim with a courtyard pool, Goan kitchen and sunset deck.', 4),
(3, 'Rajmahal Heritage Stay', 'Jaipur', 'Restored haveli in the old city with courtyards, frescoed rooms and a rooftop restaurant.', 4),
(4, 'The Capital Residency', 'New Delhi', 'Quiet, central Delhi stay near Connaught Place with a business lounge and garden cafe.', 4),
(5, 'Lakeview Palace Udaipur', 'Udaipur', 'Lakeside rooms with balconies over Lake Pichola, spa and Rajasthani dining.', 5),
(6, 'Himalayan Pine Retreat', 'Manali', 'Mountain-view retreat with heated rooms, a library lounge and guided treks.', 3);
INSERT INTO hotel_amenities (hotel_id, amenity) VALUES
(1,'Free Wi-Fi'),(1,'Swimming pool'),(1,'Restaurant'),(1,'Gym'),(1,'Airport shuttle'),
(2,'Free Wi-Fi'),(2,'Swimming pool'),(2,'Beach access'),(2,'Restaurant'),
(3,'Free Wi-Fi'),(3,'Restaurant'),(3,'Heritage walk'),(3,'Courtyard'),
(4,'Free Wi-Fi'),(4,'Business lounge'),(4,'Restaurant'),(4,'Gym'),
(5,'Free Wi-Fi'),(5,'Spa'),(5,'Lake view'),(5,'Restaurant'),
(6,'Free Wi-Fi'),(6,'Mountain view'),(6,'Trekking'),(6,'Bonfire');
INSERT INTO room_categories (id, hotel_id, name, description, price_per_night, total_rooms, max_guests) VALUES
(1, 1, 'Deluxe Sea View', 'King bed, sea-facing balcony, work desk.', 9500, 5, 2),
(2, 1, 'Executive Suite', 'Separate living room, lounge access, bathtub.', 16500, 2, 3),
(3, 1, 'Standard Room', 'Queen bed, city view, tea/coffee kit.', 6200, 8, 2),
(4, 2, 'Garden Room', 'Ground-floor room opening onto the courtyard garden.', 4800, 6, 2),
(5, 2, 'Beach Villa', 'Private sit-out, outdoor shower, sea breeze.', 11000, 3, 4),
(6, 3, 'Heritage Room', 'Frescoed walls, four-poster bed, courtyard view.', 5400, 4, 2),
(7, 3, 'Royal Suite', 'Two rooms, jharokha balcony, butler service.', 12500, 2, 3),
(8, 4, 'Superior Room', 'King bed, blackout curtains, lounge access.', 5800, 7, 2),
(9, 4, 'Family Room', 'Two double beds, seating area, sleeps four.', 7900, 3, 4),
(10, 5, 'Lake View Room', 'Balcony over the lake, seating for two.', 8800, 5, 2),
(11, 5, 'Palace Suite', 'Living room, lake-facing terrace, spa credit.', 15200, 2, 3),
(12, 6, 'Pine View Room', 'Mountain view, heater, kettle and reading nook.', 3900, 6, 2),
(13, 6, 'Family Cottage', 'Two bedrooms, fireplace, private deck.', 7200, 2, 5);

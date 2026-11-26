# Database

Flyway migrations in `backend/src/main/resources/db/migration/` are the
source of truth and run automatically on backend start:

- `V1__schema.sql` - hotels, room_categories, bookings, hotel_amenities
- `V2__seed_data.sql` - 6 hotels, 13 room categories (2-3 per hotel)

For a manual setup, run `mysql -u root -p < database/schema.sql` then
`mysql -u root -p hotel_booking < database/seed.sql`.

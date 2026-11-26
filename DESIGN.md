# Design write-up - Hotel Booking Portal

## 1. Architecture

```
Browser
  |
  |  (production)                (local dev)
  v                              v
Nginx (frontend container)   Angular dev server (proxy.conf.json)
  |  /api/* -> backend:8080       |  /api/* -> localhost:8080
  |  /*    -> Angular SPA         |
  v                              v
Spring Boot backend (REST, :8080)
  |  Spring Data JPA / Hibernate
  v
MySQL 8 (Flyway-managed schema)
```

One rule governs the whole deployment: **the browser never addresses
the backend directly**. In production Nginx proxies `/api/` to the
backend service; in development the Angular proxy does the same job.
That is why the frontend API base is the relative path `/api` in both
`environment.ts` and `environment.prod.ts` - there is no dev/prod URL
to drift apart, and no hardcoded `localhost:8080` anywhere in the
frontend source. The backend is a plain stateless REST service, so it
can be scaled horizontally behind the proxy; the only shared mutable
state is MySQL, and the booking transaction (below) is what makes
that safe.

## 2. Database design

| Table | Purpose |
|---|---|
| `hotels` | Hotel metadata: name, location, description, star rating, image URL |
| `hotel_amenities` | One row per amenity (`@ElementCollection`) |
| `room_categories` | A hotel has **many** categories (Deluxe, Suite, Standard...), each with `price_per_night`, `total_rooms`, `max_guests`, and a `@Version` column |
| `bookings` | One row per booking: reference (unique), category, guest name/email, `check_in`, `check_out`, `nights`, `total_amount`, `status` (`CONFIRMED`/`CANCELLED`) |

Key constraints and indexes:

- `bookings.reference` is UNIQUE; references are generated as
  `TC-` + 8 unambiguous characters, retried on collision.
- Composite index `bookings(room_category_id, status, check_in, check_out)`
  exists precisely for the availability query - the hot query in the
  system - so counting overlapping bookings is an index scan, not a
  table scan.
- Availability is **derived, never stored**: `available = total_rooms -
  COUNT(overlapping CONFIRMED bookings)`. There is no inventory table
  to drift out of sync with bookings, and cancellation needs no
  compensating write - a cancelled row simply stops counting.
- `room_categories.version` supports optimistic locking as a second
  line of defence; the booking path uses a pessimistic lock (section 6).

Seed data (Flyway `V2__seed_data.sql`): 6 hotels across Mumbai, Goa,
Jaipur, New Delhi, Udaipur and Manali, with 2-3 categories each
(13 categories total). The multi-category seed is deliberate: it is
what makes the "first category only" bug observable and testable.

## 3. API design

All responses share one error shape (see `GlobalExceptionHandler`):
`{timestamp, status, error, message, path, fieldErrors?}`.

| Endpoint | Purpose |
|---|---|
| `GET /api/hotels?location=` | List hotels (cached metadata) |
| `GET /api/hotels/{id}?checkIn=&checkOut=` | Hotel detail; with dates, every category carries live `availableRooms` |
| `PUT /api/hotels/{id}` | Edit hotel name/description; evicts the hotel caches (the invalidation seam) |
| `GET /api/hotels/{id}/flexible-dates?roomCategoryId=&checkIn=&checkOut=` | Surprise feature: ±3-day options with totals and availability |
| `GET /api/bookings/quote?roomCategoryId=&checkIn=&checkOut=` | Backend-priced quote (nights + total) shown before confirming |
| `POST /api/bookings` | Create a booking; 201 with reference, or 400/404/409 |
| `GET /api/bookings/{reference}?email=` | Retrieve a booking (reference + email must match) |
| `POST /api/bookings/{reference}/cancel?email=` | Cancel; releases the room |

Validation is layered: Bean Validation on the request DTO (blank name,
bad email -> 400 with per-field errors), then service-level date rules
(check-in in the past, check-out not after check-in -> 400), then
availability (409 Conflict when the last room is gone). The frontend
mirrors the date rules for UX but never decides anything: the total is
computed only by `PricingService` on the backend, and the quote
endpoint uses that same service, so the shown price and the charged
price cannot disagree.

## 4. Booking logic

- **Dates:** check-in must be today or later; check-out must be after
  check-in. Nights = `ChronoUnit.DAYS.between(checkIn, checkOut)`.
- **Pricing:** `total = pricePerNight x nights`, in INR, computed in
  `PricingService` on the backend.
- **Overlap:** stays are half-open intervals `[checkIn, checkOut)`.
  Two bookings overlap iff `a.checkIn < b.checkOut AND a.checkOut >
  b.checkIn`. A guest arriving on the previous guest's check-out day
  therefore does not block, which is the correct hotel semantics.
- **Availability:** per category, `totalRooms - COUNT(overlapping
  CONFIRMED bookings)`. The count is done per category for **all**
  categories of the hotel - the review found the old code checked
  only the first category, so a sold-out Deluxe could hide available
  Standard rooms (and vice versa).
- **Cancellation:** status flips to `CANCELLED`; because the overlap
  query counts only `CONFIRMED` rows, the room is released in the same
  write, with no separate inventory update to forget.

## 5. Design decisions and trade-offs

- **Derived availability vs an inventory table.** Chosen: derived
  counting. It cannot drift out of sync, and cancellation is free.
  Cost: one aggregate query per availability check; mitigated by the
  composite index. An inventory-per-date table would be faster at
  very large scale but adds a second source of truth.
- **Pessimistic lock vs optimistic retry.** Chosen: pessimistic
  (`SELECT ... FOR UPDATE` on the category row) for the booking
  transaction, because a booking race is rare but its failure mode
  (overbooking) is the worst one, and a lock makes the outcome
  deterministic instead of retry-dependent. The `@Version` column
  remains for other writers. Cost: brief row contention on hot
  categories; acceptable at this scale.
- **Caffeine in-process cache vs Redis.** Hotel metadata changes
  rarely and the app is a single instance in scope, so an in-process
  cache is the simplest correct choice. Availability is deliberately
  never cached. If the service is ever scaled out, the cache must
  move to Redis (or be dropped) - the eviction call sites are already
  centralised in `HotelService`, so that change is one class.
- **Flyway vs `ddl-auto`.** Flyway owns the schema; Hibernate only
  validates (`ddl-auto=validate`). Migrations are reviewable SQL and
  the seed data is versioned with the schema.
- **Lazy loading with selective preloading.** `PreloadAllModules`
  was removed: it downloads the booking and manage chunks to every
  visitor, including one who only browses. The custom
  `SelectivePreloadingStrategy` preloads only the hotel-detail route
  (the most likely next step); the rest load on demand.
- **Angular standalone components, no UI library.** Keeps the build
  small and the code explainable in an interview; the trade-off is
  hand-rolled styling instead of a component library.

## 6. Simultaneous bookings

Two users booking the last room of the same category:

1. Both requests reach `BookingService.createBooking` in a transaction.
2. Each takes a **pessimistic write lock** on the same
   `RoomCategory` row. The second waits.
3. The first recounts overlapping CONFIRMED bookings inside its
   transaction, sees 1 room free, inserts, commits, releases the lock.
4. The second now acquires the lock and recounts - after the first
   commit - sees 0 rooms free and gets **409 Conflict**
   ("No rooms left..."). No overbooking, no silent failure.

This is verified against **real MySQL**, not H2: `BookingConcurrencyIT`
runs 10 threads against a Testcontainers MySQL 8 container and
asserts exactly one booking succeeds. The test is a `*IT` so `mvn test`
still works without Docker; `mvn verify` runs it where Docker exists.
Alternatives considered: a unique constraint on (category, date) -
unworkable, because a category has many rooms and dates are ranges;
optimistic locking with retry - correct but non-deterministic for the
user; a distributed lock - unjustified at this scale.

## 7. Surprise feature - flexible dates, cheapest stay

**What it does:** on a hotel page, "Flexible dates - cheapest stay"
lists the same stay length with check-in shifted -3 to +3 days. Each
option shows check-in/check-out, total price, and whether a room is
actually free; the cheapest *available* option is flagged, as are
your requested dates.

**Why:** the most common real traveller question after "sold out" or
"₹9,500/night" is "what if I move by a day?" - and the answer depends
on both price and availability, which only the backend can compute
together. It reuses the existing pricing and availability services,
so it cannot disagree with the booking flow.

**How:** `GET /api/hotels/{id}/flexible-dates` ->
`FlexibleDatesService.options()` shifts the window, prices each
shift with `PricingService`, checks each with
`AvailabilityService`, and marks the minimum-total available option.
The frontend renders it as a small table on the hotel detail page.
Covered by `FlexibleDatesServiceTest`.

## 8. Limitations and improvements

- No authentication, payment, or admin panel - out of scope per the
  brief. The `PUT /api/hotels/{id}` endpoint is the seam an admin
  panel would use; it exists so cache invalidation is exercised.
- One room per booking; no multi-room or guest-count pricing (the
  category's `maxGuests` is shown but not enforced as a price input).
- Prices are flat per night - no weekend/seasonal pricing, taxes, or
  discounts. The pricing service is a single seam where those would go.
- The concurrency guarantee holds per category on one database. For
  a multi-instance deployment the lock still holds (it is a row lock
  in MySQL), but the in-process Caffeine cache would need to move to
  Redis.
- No demo recording/screenshots are bundled - record one against
  `docker compose up` before submitting.
- `BookingConcurrencyIT` needs Docker; on a machine without it, run
  `mvn test` (unit + repository tests) and note the IT as not run.

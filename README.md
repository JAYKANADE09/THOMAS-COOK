# Thomas Cook - Hotel Booking Portal (corrected build, v1.1.0)

A full-stack hotel booking portal: Spring Boot + Angular + MySQL.
Browse hotels, check live availability for the selected dates, book a
room, get a booking reference, and retrieve or cancel the booking.

## Quick start (Docker - recommended)

```bash
cp .env.example .env        # change the passwords if you like
docker compose up --build
```

- App: http://localhost
- API: http://localhost/api/hotels
- Backend health: http://localhost:8080/actuator/health

Compose starts MySQL, waits until it is healthy, then starts the
backend, waits until it is healthy, then starts the frontend. The
backend runs Flyway migrations on start, so the 6 sample hotels and
their room categories appear automatically. Stop with
`docker compose down` (add `-v` to wipe the database).

## Quick start (without Docker)

Prerequisites: Java 17, Maven 3.9+, Node 20+, MySQL 8 running locally.

```bash
# 1. Database (or let Flyway create it: createDatabaseIfNotExist=true)
mysql -u root -p -e "CREATE DATABASE hotel_booking;"

# 2. Backend (port 8080)
cd backend
mvn spring-boot:run
# with explicit credentials:
# DB_URL=jdbc:mysql://localhost:3306/hotel_booking DB_USER=root DB_PASSWORD=secret mvn spring-boot:run

# 3. Frontend (port 4200, /api proxied to localhost:8080)
cd ../frontend
npm install
npm start
```

Open http://localhost:4200.

## What you can do

1. Search hotels by location, open a hotel, pick check-in/check-out.
2. See **per-category** live availability (every room category, not
   just the first) and the backend-priced total before confirming.
3. Book with name + email; you get a reference like `TC-AB12CD34`.
4. **Surprise feature - Flexible dates:** on a hotel page, "Flexible
   dates - cheapest stay" shows the same stay shifted ±3 days with
   total price and availability, flagging the cheapest workable dates.
5. Manage booking: look a booking up by reference + email, cancel it.
   Cancelling releases the room immediately.

## Tests

```bash
cd backend
mvn test          # unit + repository tests (in-memory H2, no Docker needed)
mvn verify        # also runs BookingConcurrencyIT against real MySQL
                  # via Testcontainers - needs Docker
```

Frontend config check: `grep -r "localhost:8080" frontend/src` must
return nothing (relative `/api` base in every environment).

## Verification done on 2026-11-26 (this machine)

- `mvn test` in `backend/`: **16 tests, 0 failures** - pricing,
  date validation, per-category availability (incl. back-to-back stays
  and cancellation release), cache eviction, flexible dates, and a
  MockMvc end-to-end API smoke test (list -> quote -> book -> 409 on
  the last room -> retrieve -> cancel -> rebook).
- `npm run build:prod` in `frontend/`: **succeeds**; hotel-detail,
  booking-form and manage-booking are separate lazy chunks.
- `docker-compose.yml` parses; services are mysql -> backend ->
  frontend with `service_healthy` dependencies.
- **Not run here (no Docker in this VM):** `docker compose up` and
  `mvn verify` (the Testcontainers `BookingConcurrencyIT` against
  real MySQL). Run those two on a machine with Docker before
  submitting - they are the final checks for issues 1, 5 and 8.

## Project layout

```
docker-compose.yml     MySQL + backend + frontend, with healthchecks
backend/               Spring Boot 3.3 / Java 17 (Maven)
  src/main/java/...    controllers, services, repositories, models, DTOs
  src/main/resources/db/migration/   Flyway V1 schema + V2 seed (6 hotels)
  src/test/java/...    unit, repository, cache and concurrency tests
frontend/              Angular 18 (standalone components, lazy routes)
  src/app/             services use relative '/api'; selective preloading
  proxy.conf.json      dev proxy; nginx.conf is the prod equivalent
database/              standalone schema.sql / seed.sql (manual setup)
DESIGN.md              architecture, DB/API design, concurrency, trade-offs
FIXES.md               review-issue -> fix -> file -> how to verify
```

## Assumptions

- One booking = one room, one category, for the whole stay.
- Overlapping stays use the half-open interval `[checkIn, checkOut)`:
  a guest checking in on another guest's check-out day does not block.
- Only CONFIRMED bookings occupy a room; CANCELLED bookings release it.
- Prices are INR per night, total = price x nights, computed on the
  backend only. No payment is taken (out of scope).
- Dates are validated on the backend even though the frontend also
  validates: check-in not in the past, check-out after check-in.

## Time spent and unfinished items

Corrected build: review fixes + tests + docs, roughly a focused
rebuild of the flagged areas (see FIXES.md). Known limits are listed
in DESIGN.md section 8 - notably, screenshots/demo recording are not
bundled (record one against `docker compose up`), and the
concurrency integration test needs Docker to run.

## AI assistance disclosure

Built with AI assistance (Muse). All code, tests and docs were
reviewed against the brief and the review findings; the concurrency
and availability behaviour is covered by automated tests listed above.

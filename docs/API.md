# WAYON REST API Documentation

Base URL (Local): `http://localhost:8080/api`  
Authentication: Bearer JWT (`Authorization: Bearer <token>`)

## Health & Reference Data (Public)
- `GET /api/health` — Returns service and MySQL connectivity status (`UP` / `DEGRADED`).
- `GET /api/locations?q=...` — Lists/searches seeded Bengaluru locations.
- `GET /api/categories` — Lists all 7 active vehicle categories and pricing rules.
- `GET /api/promos/public` — Lists active non-expired promotional codes.
- `POST /api/fares/estimate` — Computes server-side distance, ETA, and itemized fares for all 7 categories (or a specified category) plus optional promo validation.

## Authentication (`/api/auth`)
- `POST /api/auth/register` — Registers a new passenger with BCrypt password hashing and creates a wallet with 50 welcome reward points.
- `POST /api/auth/login` — Authenticates by email or 10-digit Indian mobile number + password.
- `POST /api/auth/logout` *(Auth)* — Increments `token_version` on the user record so existing JWTs are invalidated server-side.

## Dashboard (`/api/dashboard`) *(Auth)*
- `GET /api/dashboard` — Returns user profile, wallet balance, reward points, ride counts, recent 5 rides, and active promo codes.

## Bookings & Ride Tracking (`/api/bookings`) *(Auth)*
- `POST /api/bookings` — Validates route & promo on server, dispatches an available demo driver with pessimistic locking, and persists the booking (supports `idempotencyKey`).
- `GET /api/bookings?status=ALL|UPCOMING|ONGOING|COMPLETED|CANCELLED&q=...&sort=desc|asc` — Lists the logged-in user's rides.
- `GET /api/bookings/{id}` — Fetches a single user-owned booking with full `statusHistory`.
- `PATCH /api/bookings/{id}/status` — Transitions booking to the next valid ride status.
- `POST /api/bookings/{id}/advance` — Advances booking to the next sequential demo ride status (`DRIVER_ASSIGNED` -> `DRIVER_ARRIVING` -> `DRIVER_ARRIVED` -> `RIDE_STARTED` -> `RIDE_COMPLETED`).
- `POST /api/bookings/{id}/cancel` — Cancels eligible rides (`DRIVER_ASSIGNED`, `DRIVER_ARRIVING`, `DRIVER_ARRIVED`), releases the driver, and refunds eligible `WALLET` payments inside one transaction.

## Payments & Wallet (`/api/payments`, `/api/wallet`) *(Auth)*
- `POST /api/payments` — Records `CASH`, `UPI`, or `WALLET` demo payments, handles `simulateFailure=true`, and rejects duplicate payments (`409 Conflict`).
- `GET /api/payments/booking/{bookingId}` — Lists payment attempts for a user-owned booking.
- `GET /api/wallet` — Returns wallet balance, reward points, and full transaction ledger.
- `POST /api/wallet/topup` — Adds simulated demo funds (`Rs 50` – `Rs 25,000`) with idempotency support.
- `POST /api/promos/validate` — Validates a promo code against a booking subtotal for the current user.

## Profile & Safety (`/api/profile`, `/api/safety`) *(Auth)*
- `GET /api/profile` — Returns logged-in user profile.
- `PUT /api/profile` — Updates full name, email, and mobile number (prevents duplicates).
- `PUT /api/profile/password` — Verifies current password and updates BCrypt password hash.
- `PUT /api/profile/preferences` — Updates language (`en` / `kn`) and notification flags.
- `GET /api/safety/contacts` — Lists saved trusted contacts.
- `POST /api/safety/contacts` — Adds a trusted contact (max 5).
- `PUT /api/safety/contacts/{id}` — Updates a trusted contact.
- `DELETE /api/safety/contacts/{id}` — Deletes a trusted contact.

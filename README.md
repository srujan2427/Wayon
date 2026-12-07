# WAYON — A Smart Cab Booking and Ride Management System

**Tagline:** *Move your way.*

WAYON is a full-stack cab-booking and ride-management web application built for transparent everyday mobility in Bengaluru. Users can register and sign in securely, explore seven vehicle categories (`Bike`, `Auto`, `Mini`, `Sedan`, `SUV`, `XL`, `Prime`), select pickup and destination hubs on an interactive OpenStreetMap view (with automatic offline fallback), view server-calculated itemized fares, apply promotional codes, book rides with database-backed demo driver dispatch, manage simulated payments and wallet refunds, track simulated ride progress, download receipts, manage trusted contacts in the Safety Centre, and switch between English and Kannada.

---

## 1. Problem Statement & Objectives

### Problem Statement
Everyday commuters often face opaque fare estimates, fragmented booking flows, inconsistent cancellation refund handling, and unclear safety-sharing tools.

### Objectives
- Provide a clean, responsive, light-theme passenger web interface in warm orange and white.
- Separate frontend, RESTful Spring Boot backend, and relational MySQL 8.0 persistence cleanly.
- Compute and validate all distances, fares, taxes, promo discounts, and wallet transactions strictly on the server.
- Demonstrate complete end-to-end ride lifecycle management with automated integration tests and reproducible deployment.

## 2. Stakeholders
- **Passengers / Commuters:** Register, book rides, pay via Demo UPI/Wallet/Cash, track rides, download receipts, manage safety contacts.
- **Faculty / Evaluators:** Test the complete booking lifecycle and inspect architecture, relational schema, and test coverage.
- **System Administrators / Developers:** Maintain Flyway migrations, environment configuration, security policies, and cloud hosting.

## 3. Functional & Non-Functional Requirements

### Functional Requirements
- **Authentication:** Registration with full name, email, 10-digit Indian mobile validation, password strength rules, BCrypt hashing, duplicate prevention; login via email or mobile; server-side token-version logout.
- **Locations & Maps:** 12 seeded Bengaluru hubs (Majestic, MG Road, Indiranagar, Whitefield, Electronic City, Koramangala, Hebbal, Yeshwanthpur, Kempegowda International Airport, Bengaluru City Railway Station, Jayanagar, HSR Layout), searchable suggestions, swap, browser geolocation option, manual input, Leaflet + OpenStreetMap with automatic fallback view.
- **Cab Categories & Fare Engine:** Seven categories (`Bike`, `Auto`, `Mini`, `Sedan`, `SUV`, `XL`, `Prime`) priced deterministically using Haversine distance × `1.28` urban road factor, base fare, per-km rate, time charge, platform fee, 5% GST, and promo discounts (`WAYON10`, `FIRST20`, `RIDE50`, `AIRPORT100`).
- **Booking & Demo Dispatch:** Pessimistic-locked demo driver assignment preventing double-booking of drivers, idempotency keys preventing duplicate bookings/payments, and sequential status tracking (`DRIVER_ASSIGNED` → `DRIVER_ARRIVING` → `DRIVER_ARRIVED` → `RIDE_STARTED` → `RIDE_COMPLETED`).
- **Payments, Wallet & Refunds:** Demo `UPI` (with simulated success & failure testing), `WALLET` (with balance validation and automatic cancellation refunds), and `CASH` records persisted in MySQL.
- **Ride History & Receipts:** Search, status tabs (`All`, `Upcoming`, `Ongoing`, `Completed`, `Cancelled`), sorting, details modal, eligible cancellation, and downloadable `.txt` ride receipts.
- **Safety & Settings:** SOS demonstration alert (clearly marked simulated), trusted contacts CRUD, Web Share + clipboard trip sharing, English (`en`) and Kannada (`kn`) UI toggle.

### Non-Functional Requirements
- **Security:** BCrypt (cost 12), stateless JWT with server-side `token_version` revocation, parameterized JPA queries, strict CORS, input validation, no plaintext secrets in repository.
- **Reliability:** ACID `@Transactional` wallet/booking operations, pessimistic write locks on driver dispatch and wallet updates, idempotency keys, clean API error payloads.
- **Usability & Responsiveness:** Mobile, tablet, and desktop layouts with no horizontal overflow and safe DOM rendering.

## 4. Technology Stack
- **Frontend:** HTML5, CSS3, Vanilla ES6+ JavaScript, Fetch API, Leaflet + OpenStreetMap, Lucide Icons, Google Fonts (`Plus Jakarta Sans`, `Inter`, `Noto Sans Kannada`).
- **Backend:** Java 21, Spring Boot 4.1.2, Spring WebMVC, Spring Security, Spring Data JPA / Hibernate, Jakarta Bean Validation, JJWT `0.12.6`, BCrypt, Flyway.
- **Database:** MySQL 8.0 (`InnoDB`, `utf8mb4`).

## 5. Project Structure
```text
WAYON/
├── frontend/
│   ├── index.html, login.html, register.html, dashboard.html,
│   │   booking.html, rides.html, wallet.html, profile.html, safety.html
│   ├── css/ (style.css, auth.css, dashboard.css, booking.css, responsive.css)
│   ├── js/  (config.js, i18n.js, api.js, auth.js, dashboard.js, booking.js,
│   │         fare.js, tracking.js, payment.js, rides.js, wallet.js, profile.js, safety.js)
│   └── assets/ (wayon-logo.svg, hero-cab.svg, vehicles/*.svg)
├── backend/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/wayon/ (config, controller, dto, entity, exception, repository, security, service)
│       ├── main/resources/ (application.yml, db/migration/V1__init_schema.sql, V2__seed_demo_data.sql)
│       └── test/java/com/wayon/WayonIntegrationTest.java
├── database/erd.md
├── docs/ (API.md, DEPLOYMENT.md)
├── docker-compose.yml
├── render.yaml
└── README.md
```

## 6. Local Setup Instructions

### Prerequisites
- Java 21+, Maven 3.9+, MySQL 8.0+ (or Docker & Docker Compose).

### Option A: Docker Compose (Recommended Local Stack)
```bash
docker compose up --build
```
- Frontend: `http://localhost:5500`
- Backend API: `http://localhost:8080/api/health`
- MySQL 8.0: `localhost:3306` (`wayon_db`)

### Option B: Manual Local Run
1. Start MySQL 8.0 on `localhost:3306` and set environment variables (or update local defaults):
   - `SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3306/wayon_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true`
   - `SPRING_DATASOURCE_USERNAME=root`
   - `SPRING_DATASOURCE_PASSWORD=<your-password>`
2. Run the Spring Boot backend (Flyway runs `V1` and `V2` automatically):
   ```bash
   cd backend
   mvn spring-boot:run
   ```
3. Serve `frontend/` over HTTP (e.g., VS Code Live Server, `npx serve frontend -p 5500`, or `python -m http.server 5500` inside `frontend/`), then open `http://localhost:5500`.

## 7. Testing Instructions
With a local MySQL 8.0 test instance running (default port `3307` in `application-test.yml` or overridden via `TEST_DB_URL`):
```bash
cd backend
mvn test
```

## 8. Documentation & References
- [REST API Reference](docs/API.md)
- [Database ERD & Schema](database/erd.md)
- [Public Deployment Guide](docs/DEPLOYMENT.md)

## 9. Public URL & Repository
- **Public Website URL:** *Pending cloud deployment (see `docs/DEPLOYMENT.md` for live hosting setup).*
- **GitHub Repository:** *Local repository initialized in `WAYON/` (ready to push to your GitHub remote).*

## 10. Known Limitations & Future Enhancements
### Known Limitations (Explicitly Scoped for Academic Demo)
- **Demo Dispatch:** Drivers and vehicles are seeded in MySQL (`V2__seed_demo_data.sql`); there is no live external driver mobile app.
- **Simulated Tracking:** Vehicle movement on the map is interpolated between pickup and destination coordinates; it is not live driver GPS telemetry.
- **Simulated Payments & SOS:** UPI/Wallet/Cash records are persisted in MySQL for demonstration without real bank/UPI transfers, and the SOS button displays a simulated alert without dialing `112`.
- **Fallback Routing:** Distance uses Haversine × `1.28` urban road factor; if OpenStreetMap tiles fail to load, the UI switches automatically to the offline route preview fallback.

### Future Enhancements
- Real-time WebSocket driver location streaming and driver companion app.
- Turn-by-turn road routing via OSRM / GraphHopper.
- Razorpay / Stripe sandbox payment gateway webhook integration.
- Automated email/SMS ride alerts.

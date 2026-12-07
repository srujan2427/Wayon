# WAYON Database Schema & Entity-Relationship Diagram

```mermaid
erDiagram
    users ||--o| wallets : "owns"
    users ||--o{ bookings : "places"
    users ||--o{ payments : "makes"
    users ||--o{ trusted_contacts : "saves"
    users ||--o{ promo_redemptions : "redeems"

    vehicle_categories ||--o{ vehicles : "classifies"
    vehicle_categories ||--o{ bookings : "priced_by"

    drivers ||--|| vehicles : "drives"
    drivers ||--o{ bookings : "assigned_to"
    vehicles ||--o{ bookings : "used_in"

    bookings ||--o{ ride_status_history : "logs"
    bookings ||--o{ payments : "settled_by"
    bookings ||--o{ wallet_transactions : "references"
    bookings ||--o{ promo_redemptions : "applies"

    wallets ||--o{ wallet_transactions : "records"
    promo_codes ||--o{ promo_redemptions : "tracked_in"
```

## Tables Summary
- `users`: Registered passenger accounts (`email` UNIQUE, `mobile_number` UNIQUE, BCrypt `password_hash`, `token_version` for server-side logout invalidation).
- `vehicle_categories`: Seven cab classes (`BIKE`, `AUTO`, `MINI`, `SEDAN`, `SUV`, `XL`, `PRIME`) with `base_fare`, `per_km_rate`, `per_min_rate`, `platform_fee`, `tax_rate_pct`, `minimum_fare`.
- `drivers` & `vehicles`: 21 seeded demo drivers & vehicles across all 7 categories, locked with pessimistic write locks during dispatch.
- `locations`: Seeded Bengaluru corridors (`Majestic`, `MG Road`, `Indiranagar`, `Whitefield`, `Electronic City`, `Koramangala`, `Hebbal`, `Yeshwanthpur`, `Kempegowda International Airport`, `Bengaluru City Railway Station`, etc.).
- `bookings`: Complete ride booking records with itemized fares, promo code, payment status, ride status, and `(user_id, idempotency_key)` uniqueness.
- `ride_status_history`: Audit trail of every booking status transition.
- `payments`: Payment records (`CASH`, `UPI`, `WALLET`) including simulated failures and refunds.
- `wallets` & `wallet_transactions`: Non-negative balance wallet with credit/debit/refund ledger.
- `promo_codes` & `promo_redemptions`: Server-validated promotional offers (`WAYON10`, `FIRST20`, `RIDE50`, `AIRPORT100`).
- `trusted_contacts`: Passenger emergency contacts for the Safety Centre.

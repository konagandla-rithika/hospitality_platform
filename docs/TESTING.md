# Manual test plan

Run `scripts/demo.sh` for the happy path, or work through these by hand.

| # | Scenario | Steps | Expected |
|---|---|---|---|
| T-01 | Login issues a token | POST `/api/auth/login` as `admin` | 200, `accessToken` present, `role: ADMIN` |
| T-02 | Wrong password | Same with a bad password | 401, message identical to unknown-user case |
| T-03 | No token | GET `/api/rooms` with no header | 401 from the gateway |
| T-04 | Tampered token | Change one character of the signature | 401 "Invalid token" |
| T-05 | Expired token | Set `expiry-seconds: 1`, wait, retry | 401 "Token has expired" |
| T-06 | Role enforcement | POST `/api/rooms` with a GUEST token | 403 |
| T-07 | Inventory is back-of-house | GET `/api/inventory` with a GUEST token | 403 |
| T-08 | Header spoofing | Send `X-User-Role: ADMIN` with a GUEST token | 403 — the gateway strips it |
| T-09 | Self-service escalation | POST `/api/auth/register` with `"role":"ADMIN"` | 201 but the account is GUEST |
| T-10 | Availability | GET availability for a future range | Only sellable, unbooked rooms |
| T-11 | Booking | POST a reservation for a free room | 201, `totalAmount` > 0, status CONFIRMED |
| T-12 | Double booking | Repeat T-11 with an overlapping range | 409 |
| T-13 | Adjacent booking | Book `checkIn` = previous `checkOut` | 201 — half-open interval |
| T-14 | Past date | Book with `checkIn` = yesterday | 400 |
| T-15 | Over capacity | Book a SINGLE for 4 guests | 400 |
| T-16 | Check-in / check-out | Check in, then out | Room goes OCCUPIED then CLEANING |
| T-17 | Illegal transition | Check out a CONFIRMED booking | 409 |
| T-18 | Guest isolation | GET another guest's reservation id | 404 |
| T-19 | Cancellation frees dates | Cancel, then rebook the same range | 201 |
| T-20 | Stock consume | Consume 5 towels | Quantity drops, movement recorded |
| T-21 | Negative stock | Consume more than on hand | 409 |
| T-22 | Low stock report | GET `/api/inventory/low-stock` | Disinfectant (14 ≤ 20) is listed |
| T-23 | Dynamic pricing | Quote a Friday night vs a Tuesday night | Friday is dearer |
| T-24 | Pricing outage | Stop pricing-service, then book | 201 at base rate; warning logged |
| T-25 | Discovery | Open `http://localhost:8761` | Five instances listed UP |

## Automated tests

`pricing-service` ships JUnit 5 tests for the rate engine:

```bash
mvn -pl pricing-service test
```

## Automated tests

- `PricingEngineTest` - rate rules.
- `RouteAuthorizationTest`, `JwtValidatorTest` (gateway) - role matrix, signature/issuer/expiry/short-secret rejection.
- `ReservationServiceTest` - date validation and guest ownership.

Run with `mvn test`.

## Extra manual checks

- Calling `http://localhost:8082/api/rooms` directly (bypassing the gateway) returns 403.
- Two simultaneous `POST /api/reservations` for the same room and dates: exactly one 201, one 409.

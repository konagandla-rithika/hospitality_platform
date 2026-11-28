# Problem Analysis and Requirement Specification

**System:** Hospitality Inventory Control & Dynamic Room Reservation Platform

---

## 1. Problem statement

Mid-sized hotels typically run three disconnected systems: a reservation register (often a
spreadsheet or a legacy desktop PMS), a stock register for linen, toiletries and minibar
items, and a rate sheet that is revised by hand. The consequences are predictable:

| Problem | Operational effect |
|---|---|
| Room calendar held in one non-transactional file | Double-booking; a room sold twice for overlapping dates |
| Rates revised manually, weekly at best | Rooms sold below market on peak weekends, empty on weak weekdays |
| Stock counted on paper at month end | Stock-outs of linen/toiletries mid-service; unrecorded pilferage |
| Single shared login for all staff | No audit trail; no way to say who cancelled a booking or wrote off stock |
| One monolithic app | Rate-engine changes force a redeploy of the booking path, so changes are made rarely |

The platform addresses these with one transactional source of truth per concern, exposed
as independently deployable services behind a single authenticated entry point.

## 2. Stakeholders and goals

| Actor | Goal | Role in the system |
|---|---|---|
| Guest | Search availability, book, view and cancel own bookings | `GUEST` |
| Front-desk agent | Check guests in/out, see all bookings, issue amenities | `STAFF` |
| Housekeeping supervisor | Record consumption, request restock, see low-stock list | `STAFF` |
| Hotel administrator | Manage the room catalogue, tariffs, stock master, staff accounts | `ADMIN` |
| Revenue manager | Tune pricing rules without touching booking code | via `pricing` config |

## 3. Functional requirements

| ID | Requirement | Priority | Realised by |
|---|---|---|---|
| FR-01 | Register a guest account and authenticate with username/password | Must | auth-service |
| FR-02 | Issue a signed, time-limited access token carrying the caller's role | Must | auth-service |
| FR-03 | Create, update, list and retire rooms with type, capacity and base tariff | Must | room-service |
| FR-04 | Track housekeeping state per room (available / occupied / cleaning / maintenance) | Must | room-service |
| FR-05 | Maintain stock items with quantity on hand, reorder level and unit cost | Must | room-service |
| FR-06 | Record every stock receipt and consumption as an immutable movement | Must | room-service |
| FR-07 | Report items at or below reorder level | Must | room-service |
| FR-08 | Reject a consumption that would drive stock negative | Must | room-service |
| FR-09 | List rooms free for a given date range and room type | Must | reservation-service |
| FR-10 | Create a reservation, rejecting any overlap with an active booking | Must | reservation-service |
| FR-11 | Quote a nightly-priced total from base tariff, day of week, season, lead time, length of stay and live occupancy | Must | pricing-service |
| FR-12 | Check in and check out, transitioning both booking and room state | Must | reservation-service |
| FR-13 | Cancel a booking, releasing the dates back to inventory | Must | reservation-service |
| FR-14 | Restrict each operation to the roles entitled to it | Must | api-gateway + services |
| FR-15 | A guest may read and cancel only their own reservations | Must | reservation-service |
| FR-16 | Expose one external base URL for all APIs | Must | api-gateway |
| FR-17 | Continue selling rooms at base rate if the pricing service is down | Should | reservation-service |

## 4. Non-functional requirements

| ID | Requirement | How it is met |
|---|---|---|
| NFR-01 | Passwords never stored in recoverable form | BCrypt, work factor 12 |
| NFR-02 | Stateless authentication; no server-side session store | Signed JWT, verified at the gateway |
| NFR-03 | Services independently deployable and restartable | Separate Spring Boot apps, separate schemas |
| NFR-04 | New instances discoverable without config changes | Eureka registry + `lb://` client-side load balancing |
| NFR-05 | Partial failure must not cascade | Feign timeouts (3s connect / 5s read) and graceful-degradation handling in `ReservationService` (base-rate fallback, 503 on unverifiable room) |
| NFR-06 | Consistent, non-leaking error format | `GlobalExceptionHandler` per service |
| NFR-07 | No lost updates under concurrent writes | JPA `@Version` optimistic locking on rooms, stock and reservations |
| NFR-08 | Tariff rules changeable without redeploying booking code | `pricing.*` externalised configuration |
| NFR-09 | Every stock change attributable to a user | `performed_by` on `stock_movements`, taken from the verified token |

## 5. Key use case: book a room (FR-09 to FR-11)

1. Guest authenticates; auth-service returns a JWT carrying `sub`, `uid` and `role`.
2. Guest calls `GET /api/reservations/availability?checkIn&checkOut&type`.
3. The gateway verifies the token, injects `X-User-Name` / `X-User-Role`, routes to reservation-service.
4. reservation-service asks room-service for sellable rooms, subtracts rooms whose calendar
   overlaps the requested range, returns the remainder.
5. Guest posts the chosen `roomId` to `POST /api/reservations`.
6. reservation-service re-checks the overlap inside a transaction, reads live occupancy from
   room-service, asks pricing-service for a nightly-priced quote, and persists the booking.
7. On check-in, reservation-service flips the room to `OCCUPIED`; on check-out, to `CLEANING`.

## 6. Domain rules

- The stay interval is half-open, `[checkIn, checkOut)`. A guest leaving on the 5th does not
  block another guest arriving on the 5th. The overlap test is
  `existing.checkIn < requested.checkOut AND existing.checkOut > requested.checkIn`.
- Only `CONFIRMED` and `CHECKED_IN` bookings block a calendar. `CANCELLED`, `CHECKED_OUT`
  and `NO_SHOW` do not.
- A room in `MAINTENANCE` or `OUT_OF_SERVICE` is never sellable, whatever its calendar says.
- Housekeeping state and calendar availability are independent facts; neither can be derived
  from the other, which is why the two live in different services.
- Stock on hand may never go negative; a request that would do so is rejected, not clamped.
- Nightly pricing multipliers compound but are clamped to [0.70, 2.00] of the base tariff.

## 7. Out of scope

Payment capture and refunds, channel-manager/OTA sync, housekeeping rostering,
multi-property tenancy, guest loyalty, and email/SMS notification.

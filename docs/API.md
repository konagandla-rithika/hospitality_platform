# API Reference

All calls go through the gateway at `http://localhost:8080`.
Every endpoint except the four public ones needs `Authorization: Bearer <token>`.

## auth-service

| Method | Path | Roles | Body / notes |
|---|---|---|---|
| POST | `/api/auth/register` | public | `{username, email, password, fullName}` → always creates a GUEST |
| POST | `/api/auth/login` | public | `{username, password}` → `{accessToken, expiresInSeconds, role}` |
| POST | `/api/auth/validate` | public | Introspects the `Authorization` header |
| POST | `/api/auth/users` | ADMIN | Same body plus `role` (ADMIN/STAFF/GUEST) |
| GET | `/api/auth/me` | any | Profile of the token holder |

## room-service — rooms

| Method | Path | Roles | Notes |
|---|---|---|---|
| GET | `/api/rooms` | any | Optional `?type=` or `?status=` |
| GET | `/api/rooms/bookable` | any | Excludes MAINTENANCE / OUT_OF_SERVICE |
| GET | `/api/rooms/occupancy` | any | `{occupancyRate}` — demand signal for pricing |
| GET | `/api/rooms/{id}` | any | |
| POST | `/api/rooms` | ADMIN | `{roomNumber, type, basePrice, capacity, floorNumber, amenities}` |
| PUT | `/api/rooms/{id}` | ADMIN | Full update |
| PUT | `/api/rooms/{id}/status` | ADMIN, STAFF | `{"status":"CLEANING"}` |
| DELETE | `/api/rooms/{id}` | ADMIN | 409 if the room is occupied |

## room-service — inventory

| Method | Path | Roles | Notes |
|---|---|---|---|
| GET | `/api/inventory` | ADMIN, STAFF | Optional `?category=` |
| GET | `/api/inventory/low-stock` | ADMIN, STAFF | At or below reorder level |
| GET | `/api/inventory/{id}` | ADMIN, STAFF | Includes computed `stockValue` |
| GET | `/api/inventory/{id}/movements` | ADMIN, STAFF | Audit trail, newest first |
| POST | `/api/inventory` | ADMIN, STAFF | `{sku, name, category, quantityOnHand, reorderLevel, unitOfMeasure, unitCost}` |
| POST | `/api/inventory/{id}/receive` | ADMIN, STAFF | `{quantity, reason}` |
| POST | `/api/inventory/{id}/consume` | ADMIN, STAFF | `{quantity, reason}` — 409 if it would go negative |
| DELETE | `/api/inventory/{id}` | ADMIN, STAFF | |

## reservation-service

| Method | Path | Roles | Notes |
|---|---|---|---|
| GET | `/api/reservations/availability` | any | `?checkIn=YYYY-MM-DD&checkOut=YYYY-MM-DD&type=DOUBLE` |
| POST | `/api/reservations` | any | `{roomId, checkIn, checkOut, guests}` — 409 on overlap |
| GET | `/api/reservations` | any | GUEST sees own; ADMIN/STAFF see all |
| GET | `/api/reservations/{id}` | any | 404 for a guest requesting someone else's |
| POST | `/api/reservations/{id}/check-in` | ADMIN, STAFF | Room → OCCUPIED |
| POST | `/api/reservations/{id}/check-out` | ADMIN, STAFF | Room → CLEANING |
| POST | `/api/reservations/{id}/cancel` | any | Guest may cancel only their own |

## pricing-service

| Method | Path | Roles | Notes |
|---|---|---|---|
| POST | `/api/pricing/quote` | any | `{roomType, basePrice, checkIn, checkOut, occupancyRate}` → per-night breakdown, subtotal, tax, total |

## Error shape

```json
{
  "timestamp": "2026-09-21T09:15:04.882Z",
  "status": 409,
  "error": "Conflict",
  "message": "Room is already booked for part of 2026-10-02 to 2026-10-05",
  "path": "/api/reservations"
}
```

| Status | Meaning here |
|---|---|
| 400 | Validation failure, bad date range, unknown enum value |
| 401 | Missing, malformed, expired or unsigned token |
| 403 | Authenticated, but the role may not call that route |
| 404 | Not found, or hidden from this caller on purpose |
| 409 | Business conflict: double booking, negative stock, illegal state transition |
| 503 | A downstream service could not be reached and the call cannot proceed safely |

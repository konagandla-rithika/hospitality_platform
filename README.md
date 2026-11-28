# Hospitality Inventory Control & Dynamic Room Reservation Platform

A Spring Boot / Spring Cloud microservices backend for a hotel: room catalogue and
consumable stock control, a double-booking-proof reservation calendar, a dynamic rate
engine, JWT authentication and an API gateway with service discovery.

## Services

| Module | Port | Responsibility |
|---|---|---|
| `discovery-server` | 8761 | Eureka registry |
| `api-gateway` | 8080 | Single entry point: routing, JWT verification, role rules, CORS |
| `auth-service` | 8081 | Users, BCrypt credentials, roles, token issuance |
| `room-service` | 8082 | Room catalogue, housekeeping state, stock items and movements |
| `reservation-service` | 8083 | Booking calendar, availability, check-in/out, cancellation |
| `pricing-service` | 8084 | Nightly dynamic rate engine |

Only port 8080 is meant to be called by clients.

## Requirements

- JDK 17 or newer
- Maven 3.8+
- `curl` and `jq` for the demo script (optional)

## Run it

```bash
mvn clean install -DskipTests     # build all six modules
./scripts/run-all.sh              # start in dependency order, logs land in ./logs
./scripts/demo.sh                 # end-to-end walkthrough
./scripts/stop-all.sh
```

Or start modules individually, registry first:

```bash
cd discovery-server && mvn spring-boot:run
cd auth-service     && mvn spring-boot:run
cd room-service     && mvn spring-boot:run
cd pricing-service  && mvn spring-boot:run
cd reservation-service && mvn spring-boot:run
cd api-gateway      && mvn spring-boot:run
```

Check `http://localhost:8761` — five clients should show as UP before you call the API.

## Seeded demo accounts

| Username | Password | Role |
|---|---|---|
| `admin` | `Admin@12345` | ADMIN |
| `frontdesk` | `Staff@12345` | STAFF |
| `guest1` | `Guest@12345` | GUEST |

Five rooms and five stock items are seeded too (one item is deliberately below its
reorder level so the low-stock report has something in it).

## Quick start with curl

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"guest1","password":"Guest@12345"}' | jq -r .accessToken)

curl "http://localhost:8080/api/reservations/availability?checkIn=2026-10-02&checkOut=2026-10-05" \
  -H "Authorization: Bearer $TOKEN"

curl -X POST http://localhost:8080/api/reservations \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"roomId":2,"checkIn":"2026-10-02","checkOut":"2026-10-05","guests":2}'
```

## How this maps to the assessment rubric

| # | Criterion | Where it is evidenced |
|---|---|---|
| 1 | Microservices design and service discovery | Six modules (`discovery-server`, `api-gateway`, `auth-service`, `room-service`, `reservation-service`, `pricing-service`). Eureka server + `@EnableDiscoveryClient` clients, `lb://` gateway routes, `@FeignClient` by service name, externalised `EUREKA_URL`, Feign timeouts, base-rate fallback when pricing is down, 503 when room-service is down, `GlobalExceptionHandler` in every service. See `docs/ARCHITECTURE.md`. |
| 2 | REST API and HTTP methods | GET/POST/PUT/DELETE across rooms, inventory and reservations; `@Valid` request DTOs; 200/201/204/400/401/403/404/409/503 status codes; one JSON error shape (timestamp, status, error, message, path); responses are DTOs, never entities. See `docs/API.md`. |
| 3 | Security | HS256 JWT issued by auth-service (BCrypt 12), verified at the gateway (signature, issuer, expiry), route-level role rules (`RouteAuthorization`), role and ownership re-checked inside services, `X-User-*` spoof stripping, internal-token guard (`InternalAuthFilter`) so services cannot be called around the gateway, explicit CORS, stateless sessions, H2 console disabled. |
| 4 | Database and CRUD | Spring Data JPA repositories, JPQL queries, `@ManyToOne` `StockMovement` to `InventoryItem`, `@Transactional` service methods, `@Version` optimistic locking, per-room pessimistic lock (`RoomLock`) that makes double-booking impossible under concurrency. |
| 5 | Team coordination | See the contribution table below and the GitHub commit history. |

## Team contributions

Fill this in before submission and make sure each person has commits under their own name,
works on feature branches and merges through pull requests.

| Member | Responsibility | Modules / files |
|---|---|---|
| _name 1_ | Discovery server, API gateway, JWT filter | `discovery-server`, `api-gateway` |
| _name 2_ | Auth service, security configuration | `auth-service` |
| _name 3_ | Room and inventory service | `room-service` |
| _name 4_ | Reservation and pricing services, tests | `reservation-service`, `pricing-service` |

## Design notes worth defending in a viva

- **Half-open stay intervals.** `[checkIn, checkOut)`, so a same-day check-out/check-in pair
  is not a clash. The overlap query is in `ReservationRepository.findOverlapping`.
- **Housekeeping state ≠ availability.** A room can be `AVAILABLE` today and still unbookable
  next week. Neither fact derives from the other, which is why they live in different services.
- **Rooms and stock share a service on purpose.** Both are physical hotel assets maintained by
  the same staff in the same shift. Splitting them would create two chatty services with no
  independent lifecycle.
- **Availability is *not* its own service.** It is derived from the reservation calendar;
  separating it would spread the no-double-booking invariant across two databases.
- **Graceful degradation.** If pricing-service is down, bookings still complete at base rate.
  If room-service is down, bookings are refused with 503 rather than written against a room
  that could not be verified — an unverifiable write is worse than a failed one.
- **Optimistic locking** (`@Version`) on rooms and stock items stops lost updates.
- **Double-booking guard.** `ReservationService.create` takes a pessimistic write lock on a
  per-room `RoomLock` row before the overlap check, so concurrent bookings of one room are
  serialised.

## Documentation

- `docs/REQUIREMENTS.md` — problem analysis and requirement specification
- `docs/ARCHITECTURE.md` — service decomposition, discovery, gateway and JWT design
- `docs/API.md` — full endpoint reference with roles and error shapes
- `docs/TESTING.md` — 25-case manual test plan plus the automated pricing tests

## Not production-ready as-is

H2 in-memory databases (data is lost on restart), a shared symmetric JWT secret committed as
a default, no refresh tokens or revocation, and no TLS. `docs/ARCHITECTURE.md` §5 lists each
limitation and what would replace it. `scripts/run-all.sh` generates a random `JWT_SECRET` and `INTERNAL_TOKEN` per run; set
both yourself if you start modules individually outside the script.

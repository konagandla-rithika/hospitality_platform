# Microservice Identification, Service Discovery and Gateway Design

## 1. How the services were identified

Decomposition follows bounded contexts: each service owns one model, one database
schema, and one reason to change. No service reads another service's tables.

| Candidate concern | Decision | Reason |
|---|---|---|
| Identity, credentials, roles | **auth-service** | Different security posture and change cadence from everything else; the only component that may read password hashes |
| Room catalogue + housekeeping state + consumable stock | **room-service** | Both are *physical hotel assets* maintained by the same staff, changed in the same shift, and read together at check-in. Splitting them would produce two chatty services with no independent lifecycle |
| Booking calendar and stay lifecycle | **reservation-service** | The transactional core; highest write volume and the only place where the double-booking invariant can be enforced |
| Tariff computation | **pricing-service** | Rules change weekly while booking code is stable; stateless and CPU-bound, so it scales on a different axis |
| Routing, edge auth, CORS | **api-gateway** | Cross-cutting; belongs at the edge, not duplicated in four services |
| Registry | **discovery-server** | Infrastructure for locating the above |

Deliberately *not* split: "inventory" into its own service, and "availability" out of
reservations. Availability is derived from the reservation calendar, so separating it
would put one invariant across two databases and require distributed transactions.

## 2. Topology

```mermaid
flowchart TD
    C[Client: web / mobile / Postman] -->|HTTPS + Bearer JWT| G[api-gateway :8080]

    G -->|lb://auth-service| A[auth-service :8081]
    G -->|lb://room-service| R[room-service :8082]
    G -->|lb://reservation-service| V[reservation-service :8083]
    G -->|lb://pricing-service| P[pricing-service :8084]

    V -->|Feign: rooms, occupancy, status| R
    V -->|Feign: quote| P

    A -.register/heartbeat.-> E[(discovery-server :8761<br/>Eureka)]
    R -.register.-> E
    V -.register.-> E
    P -.register.-> E
    G -.fetch registry.-> E

    A --- ADB[(auth H2)]
    R --- RDB[(room H2)]
    V --- VDB[(reservation H2)]
```

## 3. Service discovery

- Every service carries `spring-cloud-starter-netflix-eureka-client` and registers under its
  `spring.application.name` on start-up, then heartbeats every 30 seconds.
- Nothing addresses anything by host and port. The gateway routes to `lb://room-service`;
  reservation-service declares `@FeignClient(name = "room-service")`. Spring Cloud
  LoadBalancer resolves the name against the registry at call time and round-robins over the
  live instances, so a second instance of room-service needs no configuration change anywhere.
- Instances that stop heartbeating are evicted, so requests are not routed into a dead node.
- `EUREKA_URL` is an environment override, so the same jar runs locally and in a container
  network without rebuilding.

Verify at `http://localhost:8761` — all five clients should be listed as UP.

## 4. API gateway configuration

| Concern | Configuration |
|---|---|
| Routing | Five explicit `Path=` predicate routes to `lb://` targets |
| Discovery locator | **Disabled** deliberately: with it enabled, any registered service is reachable at `/{service-name}/**`, which would bypass the route-level role rules |
| Authentication | `JwtAuthenticationFilter` (a `GlobalFilter` at order -100) runs before the routing filter |
| Public paths | `/api/auth/login`, `/api/auth/register`, `/api/auth/validate`, `/actuator/**` |
| Authorisation | `RouteAuthorization` — first-match-wins rules mapping method + path pattern to permitted roles |
| Identity propagation | Verified `X-User-Id`, `X-User-Name`, `X-User-Role` injected downstream; **any inbound copy of those headers is stripped first** |
| CORS | One `CorsWebFilter` at the edge; `OPTIONS` pre-flight is exempt from token checks |
| Errors | 401/403 returned as JSON from the gateway, never as an HTML error page |

### Route-level role rules

| Method | Path | Allowed roles |
|---|---|---|
| POST | `/api/auth/users` | ADMIN |
| PUT | `/api/rooms/*/status` | ADMIN, STAFF |
| POST / PUT / DELETE | `/api/rooms/**` | ADMIN |
| any | `/api/inventory/**` | ADMIN, STAFF |
| POST | `/api/reservations/*/check-in`, `/check-out` | ADMIN, STAFF |
| any | everything else | any authenticated role |

## 5. JWT authentication design

- **Issuance:** auth-service alone mints tokens. HS256 over a shared secret, with `sub`
  (username), `uid`, `role`, `iss`, `iat`, `exp` (1 hour) and `jti`.
- **Verification:** the gateway verifies signature, issuer and expiry *locally*. There is no
  network call to auth-service per request, so auth is not a latency or availability
  bottleneck for the whole platform.
- **Password storage:** BCrypt at work factor 12. Login returns an identical error for an
  unknown username and a wrong password, so the endpoint cannot be used to enumerate users.
- **Privilege escalation:** `POST /api/auth/register` always creates a `GUEST`, whatever role
  the request body asks for. Privileged accounts come only from `POST /api/auth/users`, which
  is ADMIN-gated at the gateway *and* re-checked inside auth-service.
- **Defence in depth:** services re-check the forwarded role for sensitive operations, so a
  service is not defenceless if someone reaches it directly on its internal port.
- **Ownership checks stay in the service:** the gateway cannot know whether reservation 42
  belongs to the caller, so reservation-service enforces that, returning 404 (not 403) so a
  guest cannot probe for other people's booking ids.

### Known limitations (deliberate, for a course-scale build)

1. Shared symmetric secret. Production would use RS256 with a JWKS endpoint so only
   auth-service holds the private key.
2. No refresh token or revocation list; a stolen token is valid until it expires.
3. H2 in-memory databases — data is lost on restart. Swap the datasource for PostgreSQL
   and set `ddl-auto: validate` with Flyway migrations.
4. Internal service ports are still listening on localhost, but every downstream service
   rejects requests lacking the shared `X-Internal-Token` that the gateway and Feign clients
   attach (`InternalAuthFilter`). In a real deployment only the gateway is exposed and
   service-to-service calls use mTLS.

# Seatlock design

Date: 2026-12-26
Status: approved.

## Intent

Backend of an event ticket booking service. With many concurrent buyers, no seat is ever
sold twice. The author must be able to explain every decision.

## Goals

- Correctness under contention, proven by concurrency tests.
- A measured comparison of three locking strategies.
- Indexes justified with `EXPLAIN ANALYZE`.
- A README that reports only measured numbers.

Non-goals: microservices, Kubernetes, Kafka, a complex frontend, real payments, real login.

Anti-goals: invented results; code the author cannot explain.

Target date: 15 January 2027.

## Stack

Kotlin on JDK 21, Ktor, PostgreSQL, Flyway, jOOQ everywhere, JUnit, Testcontainers,
Gradle Wrapper, Docker Compose, GitHub Actions, k6. Metrics through Micrometer in
Prometheus format. Database host port 5433.

## Schema

All timestamps are `timestamptz` and compared with the database clock. Money is integer
cents in EUR.

| Table | Key columns |
|---|---|
| `events` | `id`, `name`, `venue_name`, `starts_at` |
| `seats` | `id`, `event_id`, `section`, `row_number`, `seat_number`, `price_cents`, `status` (AVAILABLE, HELD, SOLD), `reservation_id`, `hold_expires_at`, `version` |
| `reservations` | `id`, `event_id`, `customer_id`, `status` (PENDING, CONFIRMED, CANCELLED, EXPIRED), `expires_at`, `total_cents` |
| `reservation_seats` | `reservation_id`, `seat_id`, `price_cents` |
| `tickets` | `id`, `seat_id`, `reservation_id`, `cancelled_at` |
| `payments` | `id`, `reservation_id`, `amount_cents`, `status` (PENDING, SUCCEEDED, FAILED, REFUNDED) |
| `idempotency_keys` | `customer_id`, `key`, `request_hash`, `response_status`, `response_body` |

Constraints and indexes:

- `seats`: unique `(event_id, section, row_number, seat_number)`.
- `seats`: `(hold_expires_at) WHERE status = 'HELD'`.
- `tickets`: unique `(seat_id) WHERE cancelled_at IS NULL`.
- `payments`: unique `(reservation_id) WHERE status IN ('PENDING','SUCCEEDED')`.
- `idempotency_keys`: primary key `(customer_id, key)`.
- `payments` and `idempotency_keys` carry `created_at`, used to find stale rows.

## API

| Method and path | Purpose | Main errors |
|---|---|---|
| `POST /events` | Create an event and its seats | 400 |
| `GET /events` | List events, paginated | |
| `GET /events/{id}` | Event details | 404 |
| `GET /events/{id}/seats` | Seat map | 404 |
| `POST /events/{id}/reservations` | Hold given `seatIds`, or the best N adjacent seats | 400, 404, 409 |
| `GET /reservations/{id}` | Reservation status | 404 |
| `POST /reservations/{id}/purchase` | Pay and issue tickets | 402, 409, 410 |
| `POST /reservations/{id}/cancel` | Release a hold, or refund a purchase | 404, 409 |
| `GET /health`, `GET /metrics` | Operations | |

`X-Customer-Id` stands in for login; another customer's reservation returns 404.
Reservation and purchase require an `Idempotency-Key` header.

## Behaviour

### Holds and expiry

A hold is all-or-nothing. It lasts 5 minutes (configurable), with at most 8 seats. A seat
is free if it is AVAILABLE, or HELD with `hold_expires_at` in the past. Taking over an
expired seat marks the old reservation EXPIRED; its other seats are already free by the same
rule. A background
job does the same for untouched holds; correctness does not depend on it. Reads report
expired holds as free.

### Purchase

1. In one transaction: check ownership and expiry, extend the hold past the payment
   timeout, insert a PENDING payment.
2. Call the simulated provider outside any transaction. Delay, timeout and declines are
   configurable.
3. In one transaction: on success mark seats SOLD, insert tickets, confirm the
   reservation. On decline mark the payment FAILED and keep the hold until it expires.
   If the seats were lost, refund.

A PENDING payment blocks a second purchase and cancellation (409). If the process dies
mid-payment, the background job marks stale PENDING payments FAILED.

### Cancellation

Always the whole reservation. A purchase can be cancelled only before the event starts:
tickets get `cancelled_at`, the payment becomes REFUNDED, seats become AVAILABLE.

### Idempotency

The key row is inserted before the work starts. A repeat with the same request hash
(method, path, body) returns the saved response. A different hash returns 422. A repeat
while the first is still running returns 409. Server errors delete the key so the client
can retry. A key left without a response by a crash is removed by the background job.

## Concurrency strategies

One interface for holding seats, three implementations chosen by configuration.

| Strategy | Mechanism | On conflict |
|---|---|---|
| Pessimistic | `SELECT ... FOR UPDATE` in seat id order (avoids deadlocks); `SKIP LOCKED` for best-seat search | Wait, then see the new state |
| Optimistic | `UPDATE ... WHERE id = ? AND version = ?` | 409 for chosen seats; bounded retry for best-seat |
| SERIALIZABLE | Plain reads and writes at SERIALIZABLE isolation | Retry on SQLSTATE 40001, limited attempts, then 409 |

The first two run at READ COMMITTED. The partial unique index on `tickets` is the last
line of defence for all three.

## Best adjacent seats

Input N. Output one block of N free seats with consecutive numbers in the same section and
row. Blocks rank by lowest row number, then closeness to the row centre, then lowest seat
number. A sliding window over seats sorted by section, row and number finds the best block
in one pass, O(S) for S seats after the query. No block returns 409.

## Testing

- Integration tests on real PostgreSQL through Testcontainers.
- Concurrency tests run against all three strategies: many buyers for one seat (exactly
  one wins), many buyers for few seats (no duplicates), overlapping seat sets (no
  deadlock), repeated idempotency keys (one effect), purchase racing expiry.
- Unit tests for the best-seat algorithm.

## Measurements

k6 runs the same scenario (for example, 1000 buyers for 100 seats) against each strategy
with identical data, pool size and machine. Record throughput, latency percentiles,
conflicts and retries, and the hardware used. The machine is a shared WSL2 VM, so results
compare strategies and are not production capacity.

## Observability and delivery

Structured logs with a request id; metrics for requests, conflicts, retries and expired
holds. Docker Compose runs database and app. GitHub Actions builds and tests on push.

## Approaches

| Choice | Picked | Alternative | Trade-off |
|---|---|---|---|
| Seat state | Status columns on `seats` | Unique index on active holds | The alternative is simpler but leaves little to compare |
| Data access | jOOQ | Hibernate, Exposed | SQL stays visible; needs code generation |
| Expiry | Lazy check plus cleanup job | Job only | Correct even when the job stops |
| Payment | Outside transactions | Inside one transaction | No locks held during a slow call; needs compensation |
| Best seats | Find and hold in one request | Suggest, then hold | Avoids sending buyers to the same seats |
| Venues | Text field on `events` | `venues` table | Fewer joins; no venue reuse |

## Left to the implementer

Package layout, DTO shapes, error body format, jOOQ code generation setup, job intervals,
retry limits.

## Demo page

Added 2026-12-26. One static page served by Ktor, plain HTML and JavaScript: seat map,
hold, purchase, cancel and a button that simulates 100 buyers. It polls every second. It
illustrates the backend and is not a product frontend. Built after all three strategies.

## If time permits

Waiting queue; live seat map over SSE or WebSocket.

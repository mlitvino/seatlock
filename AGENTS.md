# AGENTS.md

## Project

Seatlock is the backend of an event ticket booking service. The core requirement: with many
concurrent buyers, no seat is ever sold twice.

## Keep the docs current

Update `AGENTS.md` and `TECH_STACK.md` in the same change whenever a decision, tool,
command or project status changes.

## Language

- Write everything in files in English: code, comments, docs, commit messages.

## How to work

- Explain every decision: present the options and their trade-offs.
- Move in small steps. After each one, check that the code runs and the tests pass.
- Never invent measurement results. Only measured numbers go into the README.

## Scope

Core:

1. REST API: events, seats, reservation, purchase, cancellation.
2. Temporary seat holds that expire automatically.
3. Simulated payment and idempotent handling of repeated requests.
4. Double-selling protection, verified by concurrency tests.
5. Measured comparison of pessimistic locking, optimistic locking and SERIALIZABLE.
6. Indexes justified with `EXPLAIN ANALYZE`.
7. Finding the N best adjacent seats.
8. Logging, basic metrics and a load test (for example, 1000 buyers for 100 seats).
9. README: how to run, schema, architecture, design decisions, measurements, what would
   change at 100x scale, how AI was used and how its output was verified.

If time permits: waiting queue, real-time seat map (SSE or WebSocket).

Also planned: a small static demo page (plan Task 10).

Out of scope: microservices, Kubernetes, Kafka, a complex frontend.

## Stack

Kotlin, Ktor, PostgreSQL, Flyway, jOOQ, JUnit, Testcontainers, Docker Compose,
GitHub Actions, k6. See `TECH_STACK.md`.

## Status

Last updated: 2026-12-26

- Done: stack chosen (jOOQ for all database access).
- Approved: database schema and endpoint list.
- Approved: design (`docs/superpowers/specs/2026-12-26-seatlock-design.md`).
- Approved: implementation plan (`docs/superpowers/plans/2026-12-26-seatlock-core.md`).
- Done: Gradle wrapper, Ktor server with `GET /health` (first part of Task 1), first built
  on `build/core`, merged into `main` on 2026-12-26.
- Done: PostgreSQL 16 in Docker Compose (port 5433), database check in `/health`,
  Testcontainers tests.
- Done: GitHub Actions workflow (`.github/workflows/ci.yml`). First run on `build/core` passed (2026-12-26).
- Done: Task 2. Schema migration `V1__init.sql`, jOOQ classes generated into
  `build/generated-jooq` (package `seatlock.db`), `Tx` helper retrying 40001 and 40P01.
  Migrations run in `main()` before the server starts.
- Next: Task 3 (events and seat map).

## Commands

- `docker compose up -d --wait db` starts PostgreSQL.
- `./gradlew run` starts the server on port 8080 (`PORT` overrides).
- `./gradlew test` runs the tests.

## Commits

Keep commits small: one logical change each.

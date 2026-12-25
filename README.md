# seatlock

Backend for an event ticket booking service. Goal: no seat is ever sold twice.

Current state: database schema, generated jOOQ classes, a transaction helper and a health
endpoint. No booking API yet.

## Requirements

- JDK 21. Gradle is downloaded by the wrapper on first run.
- Docker with Compose. The build also needs Docker: it generates jOOQ classes from the
  migrations using a temporary PostgreSQL container.

## Run

Start PostgreSQL (port 5433), then the server:

```bash
docker compose up -d --wait db
```

```bash
./gradlew run
```

The server applies database migrations on startup, so it does not start without the database.
The server listens on port 8080. Set `PORT` to change it. Stop it with Ctrl+C.

```bash
curl -i http://localhost:8080/health
```

Expected: `200 OK` with the body `OK`, or `503` with `DATABASE UNAVAILABLE` when the database
is down.

The server reads `DB_URL`, `DB_USER` and `DB_PASSWORD`; the defaults match `compose.yaml`.

Stop the database with `docker compose down`. Data stays in a volume.

## Database

Migrations are in `src/main/resources/db/migration`. Tables: `events`, `seats`,
`reservations`, `reservation_seats`, `tickets`, `payments`, `idempotency_keys`.

## CI

GitHub Actions runs `./gradlew build` on every push and pull request.

## Test

Tests start their own PostgreSQL with Testcontainers, so Docker must be running.

```bash
./gradlew test
```

# seatlock

Backend for an event ticket booking service. Goal: no seat is ever sold twice.

Current state: a minimal HTTP server whose health endpoint checks PostgreSQL.

## Requirements

- JDK 21. Gradle is downloaded by the wrapper on first run.
- Docker with Compose.

## Run

Start PostgreSQL (port 5433), then the server:

```bash
docker compose up -d --wait db
```

```bash
./gradlew run
```

The server listens on port 8080. Set `PORT` to change it. Stop it with Ctrl+C.

```bash
curl -i http://localhost:8080/health
```

Expected: `200 OK` with the body `OK`, or `503` with `DATABASE UNAVAILABLE` when the database
is down.

The server reads `DB_URL`, `DB_USER` and `DB_PASSWORD`; the defaults match `compose.yaml`.

Stop the database with `docker compose down`. Data stays in a volume.

## CI

GitHub Actions runs `./gradlew build` on every push and pull request.

## Test

Tests start their own PostgreSQL with Testcontainers, so Docker must be running.

```bash
./gradlew test
```

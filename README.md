# seatlock

Backend for an event ticket booking service. Goal: no seat is ever sold twice.

Current state: a minimal HTTP server with a health endpoint. No database yet.

## Requirements

- JDK 21. Gradle is downloaded by the wrapper on first run.

## Run

```bash
./gradlew run
```

The server listens on port 8080. Set `PORT` to change it. Stop it with Ctrl+C.

```bash
curl -i http://localhost:8080/health
```

Expected: `200 OK` with the body `OK`.

## Test

```bash
./gradlew test
```

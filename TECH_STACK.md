# Tech stack

Last updated: 2026-12-26

Status: Kotlin 2.5.0, Gradle 9.9.4 (wrapper), Ktor 3.6.3 (Netty), Logback 1.6.10,
PostgreSQL 16 (Docker Compose), HikariCP 7.1.0, pgjdbc 42.7.15, Testcontainers 2.0.5,
Flyway 13.15.0, jOOQ 3.21.10 with the `dev.monosoul.jooq-docker` 9.0.14 code generation
plugin, and `kotlin.test` on JUnit are in use. GitHub Actions builds and tests on every push.
The rest is planned.

| Tool | Role | Why this choice |
|---|---|---|
| Kotlin on JDK 21 | Application language | Object-oriented JVM language with null safety |
| Ktor | HTTP server | Lightweight, little hidden behaviour |
| PostgreSQL | Database | Transactions, row locks and partial unique indexes guard against double selling |
| Flyway | Schema migrations | Versioned SQL files applied in order |
| HikariCP | Connection pool | Reuses database connections; the standard JDBC pool |
| jOOQ | Database access, used everywhere | Stays close to SQL, so locking and query plans are visible |
| JUnit | Tests | Standard JVM test framework |
| Testcontainers | Real PostgreSQL in tests | Locking behaves as it does in the running service |
| Gradle Wrapper | Build | No global Gradle install needed |
| Micrometer | Metrics | Exposes counters and timers in Prometheus format |
| Docker Compose | Local environment | Starts the database and the app |
| GitHub Actions | CI | Builds and tests on every push |
| k6 (Docker image) | Load testing | Simulates many concurrent buyers |

## Alternatives considered

- **ORM (Hibernate):** less code for simple CRUD, but the session cache and deferred
  flush make it harder to see and explain which statements run and when. That matters
  when comparing locking strategies.
- **Exposed:** simpler setup than jOOQ and more idiomatic Kotlin, but further from SQL.

## Local environment

- WSL2; JDK 21 and Docker are installed.
- Host port 5432 is used by another project, so this database will use port 5433.

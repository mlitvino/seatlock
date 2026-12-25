package seatlock

import org.testcontainers.postgresql.PostgreSQLContainer

/** One PostgreSQL container shared by all tests; Testcontainers removes it after the run. */
object TestDb {
    private val container = PostgreSQLContainer("postgres:16").apply { start() }

    val config = Config(
        dbUrl = container.jdbcUrl,
        dbUser = container.username,
        dbPassword = container.password,
    ).also { migrate(it) }
}

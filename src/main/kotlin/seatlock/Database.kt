package seatlock

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import java.sql.SQLException
import javax.sql.DataSource

fun dataSource(config: Config) = HikariDataSource(
    HikariConfig().apply {
        jdbcUrl = config.dbUrl
        username = config.dbUser
        password = config.dbPassword
        maximumPoolSize = 10
        connectionTimeout = 2_000
        // Start even if the database is down; /health reports it.
        initializationFailTimeout = -1
    },
)

/** Applies pending migrations; throws if the database is unreachable. */
fun migrate(config: Config) {
    Flyway.configure()
        .dataSource(config.dbUrl, config.dbUser, config.dbPassword)
        .load()
        .migrate()
}

fun DataSource.isHealthy(): Boolean =
    try {
        connection.use { connection ->
            connection.createStatement().use { it.execute("SELECT 1") }
        }
        true
    } catch (e: SQLException) {
        false
    }

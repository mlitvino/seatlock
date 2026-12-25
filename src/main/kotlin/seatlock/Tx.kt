package seatlock

import org.jooq.DSLContext
import org.jooq.SQLDialect
import org.jooq.impl.DSL
import java.sql.Connection
import java.sql.SQLException
import javax.sql.DataSource

enum class Isolation(val jdbcLevel: Int) {
    READ_COMMITTED(Connection.TRANSACTION_READ_COMMITTED),
    SERIALIZABLE(Connection.TRANSACTION_SERIALIZABLE),
}

/** SQLSTATEs after which PostgreSQL expects the whole transaction to be run again. */
private val RETRYABLE = setOf("40001" /* serialization failure */, "40P01" /* deadlock */)

class Tx(private val dataSource: DataSource) {
    /**
     * Runs [block] in one transaction. It may run more than once, so it must not have side
     * effects outside the database.
     */
    fun <T> run(
        isolation: Isolation = Isolation.READ_COMMITTED,
        attempts: Int = 3,
        block: (DSLContext) -> T,
    ): T {
        var attempt = 1
        while (true) {
            try {
                return once(isolation, block)
            } catch (e: Exception) {
                if (attempt++ >= attempts || !e.isRetryable()) throw e
            }
        }
    }

    // The pool restores auto-commit and isolation when the connection is returned.
    private fun <T> once(isolation: Isolation, block: (DSLContext) -> T): T =
        dataSource.connection.use { connection ->
            connection.autoCommit = false
            connection.transactionIsolation = isolation.jdbcLevel
            try {
                block(DSL.using(connection, SQLDialect.POSTGRES)).also { connection.commit() }
            } catch (e: Throwable) {
                connection.rollback()
                throw e
            }
        }

    // jOOQ wraps the driver's SQLException, so look through the causes.
    private fun Throwable.isRetryable() =
        generateSequence(this) { it.cause }.any { it is SQLException && it.sqlState in RETRYABLE }
}

package seatlock

import java.sql.Connection
import java.sql.DriverManager
import java.sql.SQLException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private const val UNIQUE_VIOLATION = "23505"

class SchemaTest {
    private val connection: Connection = TestDb.config.run {
        DriverManager.getConnection(dbUrl, dbUser, dbPassword)
    }

    private val eventId = insert(
        "INSERT INTO events (name, venue_name, starts_at) VALUES ('Show', 'Hall', now()) RETURNING id",
    )
    private val seatId = insertSeat()
    private val reservationId = insert(
        """INSERT INTO reservations (event_id, customer_id, status, expires_at, total_cents)
           VALUES ($eventId, 'alice', 'PENDING', now(), 100) RETURNING id""",
    )

    @AfterTest
    fun close() = connection.close()

    @Test
    fun `second active ticket for a seat is rejected`() {
        insertTicket()

        assertUniqueViolation { insertTicket() }
    }

    @Test
    fun `second ticket is allowed after the first is cancelled`() {
        val first = insertTicket()
        insert("UPDATE tickets SET cancelled_at = now() WHERE id = $first RETURNING id")

        insertTicket()
    }

    @Test
    fun `second pending payment for a reservation is rejected`() {
        insertPayment()

        assertUniqueViolation { insertPayment() }
    }

    @Test
    fun `duplicate seat position in an event is rejected`() {
        assertUniqueViolation { insertSeat() }
    }

    private fun insertSeat() = insert(
        """INSERT INTO seats (event_id, section, row_number, seat_number, price_cents, status)
           VALUES ($eventId, 'A', 1, 1, 100, 'AVAILABLE') RETURNING id""",
    )

    private fun insertTicket() = insert(
        "INSERT INTO tickets (seat_id, reservation_id) VALUES ($seatId, $reservationId) RETURNING id",
    )

    private fun insertPayment() = insert(
        """INSERT INTO payments (reservation_id, amount_cents, status)
           VALUES ($reservationId, 100, 'PENDING') RETURNING id""",
    )

    private fun insert(sql: String): Long = connection.createStatement().use { statement ->
        statement.executeQuery(sql).use { result ->
            result.next()
            result.getLong(1)
        }
    }

    private fun assertUniqueViolation(block: () -> Unit) {
        assertEquals(UNIQUE_VIOLATION, assertFailsWith<SQLException> { block() }.sqlState)
    }
}

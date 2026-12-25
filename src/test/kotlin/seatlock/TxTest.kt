package seatlock

import java.sql.SQLException
import java.time.OffsetDateTime
import org.jooq.exception.DataAccessException
import seatlock.db.Tables.EVENTS
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TxTest {
    private val dataSource = dataSource(TestDb.config)
    private val tx = Tx(dataSource)

    @AfterTest
    fun close() = dataSource.close()

    @Test
    fun `retries a serialization failure and then succeeds`() {
        var calls = 0

        val result = tx.run(Isolation.SERIALIZABLE) { db ->
            // A real database error, wrapped by jOOQ the same way a conflict would be.
            if (++calls == 1) db.execute("DO $$ BEGIN RAISE EXCEPTION USING ERRCODE = '40001'; END $$")
            "done"
        }

        assertEquals("done", result)
        assertEquals(2, calls)
    }

    @Test
    fun `gives up after 3 attempts on a deadlock`() {
        var calls = 0

        assertFailsWith<SQLException> {
            tx.run {
                calls++
                throw SQLException("deadlock", "40P01")
            }
        }
        assertEquals(3, calls)
    }

    @Test
    fun `does not retry other errors`() {
        var calls = 0

        assertFailsWith<DataAccessException> {
            tx.run { db ->
                calls++
                db.execute("SELECT 1 / 0")
            }
        }
        assertEquals(1, calls)
    }

    @Test
    fun `rolls back when the block fails`() {
        val name = "rolled back ${System.nanoTime()}"

        assertFailsWith<IllegalStateException> {
            tx.run { db ->
                db.insertInto(EVENTS)
                    .set(EVENTS.NAME, name)
                    .set(EVENTS.VENUE_NAME, "Hall")
                    .set(EVENTS.STARTS_AT, OffsetDateTime.now())
                    .execute()
                error("boom")
            }
        }
        assertEquals(0, tx.run { db -> db.fetchCount(EVENTS, EVENTS.NAME.eq(name)) })
    }

    @Test
    fun `runs the block at the requested isolation level`() {
        fun level(isolation: Isolation) = tx.run(isolation) { db ->
            db.fetchValue("SHOW transaction_isolation") as String
        }

        assertEquals("serializable", level(Isolation.SERIALIZABLE))
        assertEquals("read committed", level(Isolation.READ_COMMITTED))
    }
}

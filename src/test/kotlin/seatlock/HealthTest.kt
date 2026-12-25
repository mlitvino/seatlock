package seatlock

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals

class HealthTest {
    @Test
    fun `health returns 200 when the database answers`() = testApplication {
        application { module(TestDb.config) }

        val response = client.get("/health")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("OK", response.bodyAsText())
    }

    @Test
    fun `health returns 503 when the database is unreachable`() = testApplication {
        // Nothing listens on port 1, so the connection is refused.
        application { module(Config("jdbc:postgresql://localhost:1/none", "nobody", "nothing")) }

        val response = client.get("/health")

        assertEquals(HttpStatusCode.ServiceUnavailable, response.status)
        assertEquals("DATABASE UNAVAILABLE", response.bodyAsText())
    }
}

package seatlock

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationStopped
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun main() {
    val port = System.getenv("PORT")?.toInt() ?: 8080
    val config = Config.fromEnv()
    migrate(config)
    embeddedServer(Netty, port = port) { module(config) }.start(wait = true)
}

fun Application.module(config: Config) {
    val dataSource = dataSource(config)
    monitor.subscribe(ApplicationStopped) { dataSource.close() }

    routing {
        get("/health") {
            // JDBC blocks the thread, so keep it off the request-handling threads.
            val healthy = withContext(Dispatchers.IO) { dataSource.isHealthy() }
            if (healthy) {
                call.respondText("OK")
            } else {
                call.respondText("DATABASE UNAVAILABLE", status = HttpStatusCode.ServiceUnavailable)
            }
        }
    }
}

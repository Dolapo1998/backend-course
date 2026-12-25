package com.example.lab12

import com.example.auth.*
import com.example.database.DatabaseFactory
import com.example.lab10.securedTaskRoutes
import com.example.repositories.PostgresTaskRepository
import com.example.services.TaskService
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.engine.*
import io.ktor.server.metrics.micrometer.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.callloging.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.micrometer.prometheus.PrometheusConfig
import io.micrometer.prometheus.PrometheusMeterRegistry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.sql.SQLException

fun main() {
    val auth = JwtAuth(jwtSecret(), InMemoryUserRepository(courseUsers()))
    val host = System.getenv("HTTP_HOST") ?: "127.0.0.1"
    val port = System.getenv("PORT")?.toInt() ?: 8080

    DatabaseFactory.createDataSource().use { dataSource ->
        val database = DatabaseFactory.init(dataSource)
        val cache = CachedTaskRepository(PostgresTaskRepository(database))

        embeddedServer(Netty, host = host, port = port) {
            monitoredTaskModule(cache, auth, databaseHealthy = {
                dataSource.connection.use { it.isValid(2) }
            })
        }.start(wait = true)
    }
}

fun Application.monitoredTaskModule(
    cache: CachedTaskRepository,
    auth: JwtAuth,
    databaseHealthy: () -> Boolean,
    additionalRoutes: Route.() -> Unit = {}
) {
    val metrics = PrometheusMeterRegistry(PrometheusConfig.DEFAULT)
    environment.monitor.subscribe(ApplicationStopped) { metrics.close() }

    install(ContentNegotiation) { json() }
    install(MicrometerMetrics) { registry = metrics }
    install(CallLogging) {
        format { call ->
            "${call.request.httpMethod.value} ${call.request.path()} -> ${call.response.status()}"
        }
    }
    install(StatusPages) {
        exception<BadRequestException> { call, _ ->
            call.respond(HttpStatusCode.BadRequest, ErrorResponse("Invalid request body"))
        }
        exception<Exception> { call, cause ->
            if (cause is CancellationException) throw cause
            call.application.log.error("Request failed", cause)
            call.respond(HttpStatusCode.InternalServerError, ErrorResponse("Internal server error"))
        }
    }

    auth.installIn(this)

    routing {
        get("/health") {
            val healthy = withContext(Dispatchers.IO) {
                try {
                    databaseHealthy()
                } catch (_: SQLException) {
                    false
                }
            }
            val status = if (healthy) "UP" else "DOWN"
            call.respond(
                if (healthy) HttpStatusCode.OK else HttpStatusCode.ServiceUnavailable,
                HealthResponse(status, status)
            )
        }

        authRoutes(auth)

        authenticate("task-jwt") {
            securedTaskRoutes(TaskService(cache))
            get("/metrics/cache") { call.respond(cache.stats()) }
            get("/metrics") { call.respondText(metrics.scrape(), ContentType.Text.Plain) }
            additionalRoutes()
        }
    }
}

@Serializable
data class HealthResponse(val status: String, val database: String)

@Serializable
data class ErrorResponse(val error: String)
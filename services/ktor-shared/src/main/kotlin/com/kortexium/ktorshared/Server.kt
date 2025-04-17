package com.kortexium.ktorshared

import com.siliconatom.achilles.authentication.common.UnauthenticatedException
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.jetty.*
import io.ktor.server.plugins.*
import io.ktor.server.plugins.callloging.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.doublereceive.DoubleReceive
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory

private val LOGGER = LoggerFactory.getLogger(Server::class.java)
class Server(
    private val port: UInt,
    private val controllers: List<Controller>,
) {

    private var server: ApplicationEngine? = null

    fun startup(wait: Boolean) {
        server = embeddedServer(Jetty, port = port.toInt(), module = applicationModule(controllers))
        server!!.start(wait)
    }

    fun stop(graceMillis: Long) {
        if (server == null) {
            throw RuntimeException("server has not been started")
        }
        server!!.stop(graceMillis)
    }

    private fun applicationModule(controllers: List<Controller>): Application.() -> Unit {
        return fun Application.() {
            install(DoubleReceive)
            install(CallLogging)
            install(ContentNegotiation) { json(Json {
                ignoreUnknownKeys = true
            }) }
            install(StatusPages) {
                exception<Exception> { call: ApplicationCall, e ->
                    call.application.log.warn("exception encountered...", e)
                    when (e) {
                        is UnauthenticatedException -> call.respond(HttpStatusCode.Unauthorized)
                        is BadRequestException -> call.respond(HttpStatusCode.BadRequest)
                        is IllegalStateException -> call.respond(HttpStatusCode.BadRequest)
                        is IllegalArgumentException -> call.respond(HttpStatusCode.BadRequest)
                        else -> call.respond(HttpStatusCode.InternalServerError)
                    }
                }
            }

            routing {
                controllers.forEach { it.startup(this) }
            }
        }
    }
}
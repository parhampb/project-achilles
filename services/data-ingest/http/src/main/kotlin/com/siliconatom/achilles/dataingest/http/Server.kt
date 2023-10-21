package com.siliconatom.achilles.dataingest.http

import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.jetty.*
import io.ktor.server.plugins.*
import io.ktor.server.plugins.callloging.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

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
            install(CallLogging)
            install(ContentNegotiation) { json() }
            install(StatusPages) {
                exception<UnauthenticatedException> { call: ApplicationCall, _ -> call.respond(HttpStatusCode.Unauthorized) }
                exception<BadRequestException> { call: ApplicationCall, e ->
                    call.respond(HttpStatusCode.BadRequest)
                }
                exception<IllegalStateException> { call: ApplicationCall, e ->
                    call.respond(HttpStatusCode.BadRequest)
                }
                exception<IllegalArgumentException> { call: ApplicationCall, e ->
                    call.respond(HttpStatusCode.BadRequest)
                }
                exception<Exception> { call: ApplicationCall, e ->
                    call.respond(HttpStatusCode.InternalServerError)
                }
            }
            controllers.forEach { it.setupCustomModules(this) }

            routing {
                controllers.forEach { it.startup(this) }
            }
        }
    }
}
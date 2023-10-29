package com.siliconatom.achilles.segment.ktorhttp

import com.siliconatom.achilles.common.http.auth.Auth
import com.siliconatom.achilles.segment.domain.SegmentCommandHandler
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

class SegmentController<T>(
    private val authHandler: Auth,
    private val commandHandler: SegmentCommandHandler<T>,
): Controller {

    override fun setupCustomModules(application: Application) {

    }

    override fun startup(routing: Routing) {
        routing {
            post("/segments") {
                authHandler.authenticate(call.request.authorization() ?: "")

                val request = call.receive<CreateSegmentRequest>()
                val command = request.toCommand()
                commandHandler.handle(command)

                call.respond(HttpStatusCode.Created)
            }
        }
    }
}
package com.siliconatom.achilles.fallowgroups.ktorhttp

import com.siliconatom.achilles.authentication.common.Auth
import com.siliconatom.achilles.fallowgroups.domain.FallowGroupCommandHandler
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.*

class FallowGroupController<T>(
    private val jwtAuthHandler: Auth,
    private val apiAuthHandler: Auth,
    private val commandHandler: FallowGroupCommandHandler<T>,
): Controller {

    override fun setupCustomModules(application: Application) {

    }

    override fun startup(routing: Routing) {
        routing {
            route("/api/fallow-groups") {
                post {
                    jwtAuthHandler.authenticate(call.request.authorization() ?: "")

                    val request = call.receive<CreateFallowGroupRequest>()
                    val segmentId = UUID.randomUUID()
                    val command = request.toCommand(segmentId)
                    val id = commandHandler.handle(command)

                    val response = CreateFallowGroupResponse(id.toString())

                    call.respond(HttpStatusCode.Created, response)
                }

                route("/{fallowGroupId}") {

                    put("/inclusion-percentage") {
                        jwtAuthHandler.authenticate(call.request.authorization() ?: "")

                        val fallowGroupIdString = call.parameters["fallowGroupId"] ?: throw IllegalArgumentException()
                        val fallowGroupId = UUID.fromString(fallowGroupIdString)

                        val request = call.receive<SetInclusionPercentageRequest>()
                        val command = request.toCommand(fallowGroupId)
                        commandHandler.handle(command)

                        call.respond(HttpStatusCode.Accepted)
                    }

                    post("/add") {
                        apiAuthHandler.authenticate(call.request.authorization() ?: "")

                        val fallowGroupIdString = call.parameters["fallowGroupId"] ?: throw IllegalArgumentException()
                        val fallowGroupId = UUID.fromString(fallowGroupIdString)

                        val request = call.receive<AddToFallowGroupRequest>()
                        val command = request.toCommand(fallowGroupId)

                        commandHandler.handle(command)

                        call.respond(HttpStatusCode.Accepted)
                    }
                }
            }
        }
    }
}

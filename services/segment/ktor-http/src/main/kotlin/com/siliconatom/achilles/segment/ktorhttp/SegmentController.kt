package com.siliconatom.achilles.segment.ktorhttp

import com.siliconatom.achilles.common.IdGeneratorService
import com.siliconatom.achilles.authentication.common.Auth
import com.siliconatom.achilles.segment.domain.*
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.*

class SegmentController<T>(
    private val authHandler: Auth,
    private val idGeneratorService: IdGeneratorService,
    private val commandHandler: SegmentCommandHandler<T>,
    private val queryHandler: SegmentQueryHandler,
): Controller {

    override fun setupCustomModules(application: Application) {

    }

    override fun startup(routing: Routing) {
        routing {
            route("/api/segments") {
                get {
                    authHandler.authenticate(call.request.authorization() ?: "")

                    val page = call.request.queryParameters["page"]?.toUInt() ?: 1u
                    val pageSize = call.request.queryParameters["pageSize"]?.toUInt() ?: 20u

                    val query = ListSegmentsQuery(page, pageSize)

                    val segments = queryHandler.handle(query)

                    val segmentsList = segments.map { SegmentModelResponse.from(it) }

                    call.respond(HttpStatusCode.OK, segmentsList)
                }

                post {
                    authHandler.authenticate(call.request.authorization() ?: "")

                    val request = call.receive<CreateSegmentRequest>()
                    val command = request.toCommand()
                    val id = commandHandler.handle(command)

                    val response = CreateSegmentResponse(id.toString())

                    call.respond(HttpStatusCode.Created, response)
                }

                route("/{segmentId}") {
                    get {
                        authHandler.authenticate(call.request.authorization() ?: "")

                        val segmentIdString = call.parameters["segmentId"] ?: throw IllegalArgumentException()
                        val segmentId = UUID.fromString(segmentIdString)

                        val query = GetSegmentQuery(segmentId)
                        val segment = queryHandler.handle(query)

                        call.respond(HttpStatusCode.OK, SegmentModelResponse.from(segment))
                    }

                    post("/request-data-reset") {
                        authHandler.authenticate(call.request.authorization() ?: "")

                        val segmentIdString = call.parameters["segmentId"] ?: throw IllegalArgumentException()
                        val segmentId = UUID.fromString(segmentIdString)

                        val command = ResetSegmentDataCommand(segmentId)
                        commandHandler.handle(command)

                        call.respond(HttpStatusCode.Accepted)
                    }

                    post("/grouping-keys") {
                        authHandler.authenticate(call.request.authorization() ?: "")

                        val segmentIdString = call.parameters["segmentId"] ?: throw IllegalArgumentException()
                        val segmentId = UUID.fromString(segmentIdString)

                        val request = call.receive<SetSegmentGroupingKeysRequest>()
                        val command = request.toCommand(segmentId)
                        commandHandler.handle(command)

                        call.respond(HttpStatusCode.Accepted)
                    }

                    patch("/constraints") {
                        authHandler.authenticate(call.request.authorization() ?: "")

                        val segmentIdString = call.parameters["segmentId"] ?: throw IllegalArgumentException()
                        val segmentId = UUID.fromString(segmentIdString)

                        val request = call.receive<UpdateSegmentConstraintsRequest>()
                        val addedConstraints = request.addedConstraints.map {
                            SegmentConstraint(
                                id = idGeneratorService.generate().toString(),
                                it.contractId,
                                it.contractField,
                                it.operator,
                                it.value,
                            )
                        }
                        val command = AddSegmentConstraintsCommand(segmentId, addedConstraints)
                        commandHandler.handle(command)

                        call.respond(HttpStatusCode.Accepted, UpdateSegmentConstraintFieldsResponse(addedConstraints))
                    }

                    patch("/constraint-rules") {
                        authHandler.authenticate(call.request.authorization() ?: "")

                        val segmentIdString = call.parameters["segmentId"] ?: throw IllegalArgumentException()
                        val segmentId = UUID.fromString(segmentIdString)

                        val request = call.receive<UpdateSegmentConstraintRulesRequest>()

                        val command = request.toCommand(segmentId)
                        commandHandler.handle(command)

                        call.respond(HttpStatusCode.Accepted)
                    }
                }
            }
        }
    }
}
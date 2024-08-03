package com.siliconatom.achilles.contract.ktorhttp

import com.siliconatom.achilles.authentication.common.Auth
import com.siliconatom.achilles.contract.domain.*
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.*

class ComputedContractFieldController<T>(
    private val authHandler: Auth,
    private val commandHandler: ContractCommandHandler<T>,
    private val queryHandler: ContractQueryHandler,
): Controller {

    override fun setupCustomModules(application: Application) {

    }

    override fun startup(routing: Routing) {
        routing {
            route("/api") {

                get("/computed-contract-fields") {
                    authHandler.authenticate(call.request.authorization() ?: "")

                    val page = call.request.queryParameters["page"]?.toUInt() ?: 1u
                    val pageSize = call.request.queryParameters["pageSize"]?.toUInt() ?: 20u

                    val query = ListContractComputedFieldsQuery(page, pageSize)

                    val contracts = queryHandler.handle(query)

                    val contractsList = contracts.map { ContractComputedFieldsModelResponse.from(it) }

                    call.respond(HttpStatusCode.OK, contractsList)
                }

                post("/computed-contract-fields") {
                    authHandler.authenticate(call.request.authorization() ?: "")

                    val request = call.receive<CreateComputedContractFieldRequest>()
                    val command = request.toCommand()
                    val computedContractFieldId = commandHandler.handle(command)

                    call.respond(HttpStatusCode.Created, ComputedContractFieldCreatedResponse(computedContractFieldId.toString()))
                }

                get("/computed-contract-fields/{computedContractFieldId}") {
                    authHandler.authenticate(call.request.authorization() ?: "")

                    val contractIdString = call.parameters["computedContractFieldId"] ?: throw IllegalArgumentException()
                    val contractId = UUID.fromString(contractIdString)

                    val query = GetContractComputedFieldsQuery(contractId)

                    val contract = queryHandler.handle(query)

                    call.respond(HttpStatusCode.OK, ContractComputedFieldsModelResponse.from(contract))
                }

                post("/computed-contract-fields/{computedContractFieldId}/assign") {
                    authHandler.authenticate(call.request.authorization() ?: "")

                    val computedContractFieldIdString = call.parameters["computedContractFieldId"] ?: throw IllegalArgumentException()
                    val computedContractFieldId = UUID.fromString(computedContractFieldIdString)

                    val request = call.receive<AssignComputedContractFieldsRequest>()
                    val command = request.toCommand(computedContractFieldId)
                    commandHandler.handle(command)

                    call.respond(HttpStatusCode.Accepted)
                }
            }
        }
    }
}

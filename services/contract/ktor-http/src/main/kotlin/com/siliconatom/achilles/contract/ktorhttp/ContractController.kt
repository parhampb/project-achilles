package com.siliconatom.achilles.contract.ktorhttp

import com.siliconatom.achilles.common.http.auth.Auth
import com.siliconatom.achilles.contract.domain.ContractCommandHandler
import com.siliconatom.achilles.contract.domain.ContractQueryHandler
import com.siliconatom.achilles.contract.domain.GetContractQuery
import com.siliconatom.achilles.contract.domain.ListContractQuery
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.*

class ContractController<T>(
    private val authHandler: Auth,
    private val commandHandler: ContractCommandHandler<T>,
    private val queryHandler: ContractQueryHandler,
): Controller {

    override fun setupCustomModules(application: Application) {

    }

    override fun startup(routing: Routing) {
        routing {
            route("/api") {
                get("/contracts") {
                    authHandler.authenticate(call.request.authorization() ?: "")

                    val page = call.request.queryParameters["page"]?.toUInt() ?: 1u
                    val pageSize = call.request.queryParameters["pageSize"]?.toUInt() ?: 20u

                    val query = ListContractQuery(page, pageSize)

                    val contracts = queryHandler.handle(query)

                    val contractsList = contracts.map { ContractModelResponse.from(it) }

                    call.respond(HttpStatusCode.OK, listOf(contractsList))
                }

                post("/contracts") {
                    authHandler.authenticate(call.request.authorization() ?: "")

                    val request = call.receive<CreateContractRequest>()
                    val command = request.toCommand()
                    val contractId = commandHandler.handle(command)

                    call.respond(HttpStatusCode.Created, ContractCreatedResponse(contractId.toString()))
                }

                get("/contracts/{contractId}") {
                    authHandler.authenticate(call.request.authorization() ?: "")

                    val contractIdString = call.parameters["contractId"] ?: throw IllegalArgumentException()
                    val contractId = UUID.fromString(contractIdString)

                    val query = GetContractQuery(contractId)

                    val contract = queryHandler.handle(query)

                    call.respond(HttpStatusCode.OK, ContractModelResponse.from(contract))
                }

                patch("/contracts/{contractId}/fields") {
                    authHandler.authenticate(call.request.authorization() ?: "")

                    val contractIdString = call.parameters["contractId"] ?: throw IllegalArgumentException()
                    val contractId = UUID.fromString(contractIdString)

                    val request = call.receive<UpdateContractFieldsRequest>()
                    val command = request.toCommand(contractId)
                    commandHandler.handle(command)

                    call.respond(HttpStatusCode.Accepted)
                }
            }
        }
    }
}
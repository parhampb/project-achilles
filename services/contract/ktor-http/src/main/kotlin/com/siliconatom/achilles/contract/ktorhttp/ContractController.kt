package com.siliconatom.achilles.contract.ktorhttp

import com.siliconatom.achilles.common.http.auth.Auth
import com.siliconatom.achilles.contract.domain.ContractCommandHandler
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.*

class ContractController<T>(
    private val authHandler: Auth,
    private val commandHandler: ContractCommandHandler<T>,
): Controller {

    override fun setupCustomModules(application: Application) {

    }

    override fun startup(routing: Routing) {
        routing {
            post("/contracts") {
                authHandler.authenticate(call.request.authorization() ?: "")

                val request = call.receive<CreateContractRequest>()
                val command = request.toCommand()
                val contractId = commandHandler.handle(command)

                call.respond(HttpStatusCode.Created, ContractCreatedResponse(contractId.toString()))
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
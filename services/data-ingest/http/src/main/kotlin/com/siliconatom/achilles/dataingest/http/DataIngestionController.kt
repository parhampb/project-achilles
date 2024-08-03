package com.siliconatom.achilles.dataingest.http

import com.siliconatom.achilles.authentication.common.Auth
import com.siliconatom.achilles.dataingest.domain.DataIngestionCommandHandler
import com.siliconatom.achilles.dataingest.domain.IngestComputedDataCommand
import com.siliconatom.achilles.dataingest.domain.IngestDataCommand
import com.siliconatom.achilles.dataingest.serialiser.DataIngestSerialiser
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.json.Json
import java.util.*


class DataIngestionController<DataIngestBookmark>(
    private val authHandler: Auth,
    private val commandHandler: DataIngestionCommandHandler<DataIngestBookmark>
): Controller {

    override fun setupCustomModules(application: Application) {

    }

    override fun startup(routing: Routing) {
        routing {
            route("/api") {
                post("/ingest") {
                    authHandler.authenticate(call.request.authorization() ?: "")

                    val jsonString = call.receiveText()
                    if (jsonString.isBlank()) {
                        throw IllegalArgumentException()
                    }

                    val eventJsonElement = Json.parseToJsonElement(jsonString)
                    val event = DataIngestSerialiser.decode(eventJsonElement)

                    if (!event.containsKey("contractId") || event["contractId"] !is String) {
                        throw IllegalArgumentException()
                    }

                    val contractIdString = event["contractId"] as String
                    val contractId = UUID.fromString(contractIdString)
                    event.remove("contractId")

                    val command = IngestDataCommand(contractId, event)

                    commandHandler.handle(command)

                    call.respond(HttpStatusCode.Accepted)
                }

                post("/ingest/computed") {
                    authHandler.authenticate(call.request.authorization() ?: "")

                    val jsonString = call.receiveText()
                    if (jsonString.isBlank()) {
                        throw IllegalArgumentException()
                    }

                    val eventJsonElement = Json.parseToJsonElement(jsonString)
                    val event = DataIngestSerialiser.decode(eventJsonElement)

                    if (!event.containsKey("computedContractId") || event["computedContractId"] !is String) {
                        throw IllegalArgumentException()
                    }

                    val contractIdString = event["computedContractId"] as String
                    val contractId = UUID.fromString(contractIdString)

                    val fieldValue = event["value"] as Any

                    val command = IngestComputedDataCommand(contractId, fieldValue)

                    commandHandler.handle(command)

                    call.respond(HttpStatusCode.Accepted)
                }
            }
        }
    }
}

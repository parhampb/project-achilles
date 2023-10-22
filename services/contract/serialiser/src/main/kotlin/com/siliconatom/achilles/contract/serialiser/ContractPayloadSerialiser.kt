package com.siliconatom.achilles.contract.serialiser

import com.siliconatom.achilles.contract.domain.*
import com.siliconatom.achilles.eventstore.api.SerialiserPayload
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

class ContractPayloadSerialiser: SerialiserPayload {

    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    override fun encode(streamType: String, eventType: String, payload: Any): String {
        return when (ContractEvents.valueOf(eventType)) {
            ContractEvents.CREATE_CONTRACT_EVENT -> json.encodeToString(ContractCreatedEvent.serializer(), payload as ContractCreatedEvent)
            ContractEvents.CONTRACT_FIELDS_ADDED_EVENT -> json.encodeToString(ContractFieldsAddedEvent.serializer(), payload as ContractFieldsAddedEvent)
            ContractEvents.CONTRACT_FIELDS_REMOVED_EVENT -> json.encodeToString(ContractFieldsRemovedEvent.serializer(), payload as ContractFieldsRemovedEvent)
            ContractEvents.CONTRACT_FIELDS_RENAMED_EVENT -> json.encodeToString(ContractFieldsRenamedEvent.serializer(), payload as ContractFieldsRenamedEvent)
        }
    }

    override fun decode(streamType: String, eventType: String, payload: String): Any {
        return when (eventType) {
            ContractEvents.CREATE_CONTRACT_EVENT.name -> json.decodeFromString(ContractCreatedEvent.serializer(), payload)
            ContractEvents.CONTRACT_FIELDS_ADDED_EVENT.name -> json.decodeFromString(ContractFieldsAddedEvent.serializer(), payload)
            ContractEvents.CONTRACT_FIELDS_REMOVED_EVENT.name -> json.decodeFromString(ContractFieldsRemovedEvent.serializer(), payload)
            ContractEvents.CONTRACT_FIELDS_RENAMED_EVENT.name -> json.decodeFromString(ContractFieldsRenamedEvent.serializer(), payload)
            else -> throw IllegalArgumentException()
        }
    }

}
package com.siliconatom.achilles.contract.serialiser

import com.siliconatom.achilles.contract.domain.*
import com.siliconatom.achilles.eventstore.api.SerialiserPayload
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

class ComputedContractFieldPayloadSerialiser: SerialiserPayload {

    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    override fun encode(streamType: String, eventType: String, payload: Any): String {
        return when (ComputedContractFieldEvents.valueOf(eventType)) {
            ComputedContractFieldEvents.CREATE_COMPUTED_CONTRACT_FIELD_EVENT -> json.encodeToString(ComputedContractFieldCreatedEvent.serializer(), payload as ComputedContractFieldCreatedEvent)
            ComputedContractFieldEvents.COMPUTED_CONTRACT_FIELD_ASSIGNED_EVENT -> json.encodeToString(ComputedContractFieldAssignedEvent.serializer(), payload as ComputedContractFieldAssignedEvent)
        }
    }

    override fun decode(streamType: String, eventType: String, payload: String): Any {
        return when (eventType) {
            ComputedContractFieldEvents.CREATE_COMPUTED_CONTRACT_FIELD_EVENT.name -> json.decodeFromString(ComputedContractFieldCreatedEvent.serializer(), payload)
            ComputedContractFieldEvents.COMPUTED_CONTRACT_FIELD_ASSIGNED_EVENT.name -> json.decodeFromString(ComputedContractFieldAssignedEvent.serializer(), payload)
            else -> throw IllegalArgumentException()
        }
    }

}
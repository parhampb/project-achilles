package com.siliconatom.achilles.contract.serialiser

import com.siliconatom.achilles.common.serialiser.MapSerialiser
import com.siliconatom.achilles.eventstore.api.SerialiserMetadata
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

class ComputedContractFieldMetadataSerialiser: SerialiserMetadata {

    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    override fun decodeMap(streamType: String, payload: String): Map<String, Any> {
        return json.decodeFromString(MapSerialiser, payload)
    }

    override fun encodeMap(streamType: String, payload: Map<String, Any>): String {
        return json.encodeToString(MapSerialiser, payload)
    }
}
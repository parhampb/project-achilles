package com.siliconatom.achilles.common.serialiser

import com.siliconatom.achilles.eventstore.api.SerialiserMetadata
import com.siliconatom.achilles.eventstore.api.SerialiserPayload
import org.slf4j.LoggerFactory

class GlobalESSerialiser(
    private val payloadSerialisers: Map<String, SerialiserPayload>,
    private val metadataSerialisers: Map<String, SerialiserMetadata>,
    private val throwOnDecoderNotFound: Boolean = false,
): SerialiserPayload, SerialiserMetadata {

    private val LOGGER = LoggerFactory.getLogger(GlobalESSerialiser::class.java)

    override fun decode(streamType: String, eventType: String, payload: String): Any {
        if (!payloadSerialisers.containsKey(streamType)) {
            if (throwOnDecoderNotFound) throw Exception("serialiser for streamType[$streamType] not available")
            LOGGER.warn("serialiser for streamType[$streamType] not available")
            return UnsupportedData()
        }
        return payloadSerialisers[streamType]!!.decode(streamType, eventType, payload)
    }

    override fun encode(streamType: String, eventType: String, payload: Any): String {
        val serialiser = payloadSerialisers[streamType] ?: throw Exception("serialiser for streamType[$streamType] not available")
        return serialiser.encode(streamType, eventType, payload)
    }

    override fun decodeMap(streamType: String, payload: String): Map<String, Any> {
        if (!payloadSerialisers.containsKey(streamType)) {
            if (throwOnDecoderNotFound) throw Exception("serialiser for streamType[$streamType] not available")
            LOGGER.warn("serialiser for streamType[$streamType] not available")
            return emptyMap()
        }
        return metadataSerialisers[streamType]!!.decodeMap(streamType, payload)
    }

    override fun encodeMap(streamType: String, payload: Map<String, Any>): String {
        val serialiser = metadataSerialisers[streamType] ?: throw Exception("serialiser for streamType[$streamType] not available")
        return serialiser.encodeMap(streamType, payload)
    }
}
package com.siliconatom.achilles.eventstore.postgres

import com.siliconatom.achilles.eventstore.api.FullSerialiser
import com.siliconatom.achilles.eventstore.api.SerialiserMetadata
import com.siliconatom.achilles.eventstore.api.SerialiserPayload
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull

class TestSerialiser: SerialiserPayload, SerialiserMetadata, FullSerialiser {

    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    override fun decode(streamType: String, eventType: String, payload: String): Any {
        return when(eventType) {
            DummyEventType.BASIC.name -> json.decodeFromString(BasicEvent.serializer(), payload)
            DummyEventType.BASIC2.name -> json.decodeFromString(BasicEvent.serializer(), payload)
            else -> throw RuntimeException("class type of $eventType does not have a serialiser")
        }
    }

    @Suppress("UNCHECKED_CAST")
    override fun decodeMap(streamType: String, payload: String): Map<String, Any> {
        return json.decodeFromString(AnySerializer, payload) as Map<String, Any>
    }

    override fun encode(streamType: String, eventType: String, payload: Any): String {
        return when(eventType) {
            DummyEventType.BASIC.name -> json.encodeToString(BasicEvent.serializer(), payload as BasicEvent)
            DummyEventType.BASIC2.name -> json.encodeToString(BasicEvent.serializer(), payload as BasicEvent)
            else -> throw RuntimeException("class type of $eventType does not have a serialiser")
        }
    }

    override fun encodeMap(streamType: String, payload: Map<String, Any>): String {
        return json.encodeToString(AnySerializer, payload)
    }
}

object AnySerializer : KSerializer<Any> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("Any")

    override fun serialize(encoder: Encoder, value: Any) {
        val jsonEncoder = encoder as JsonEncoder
        val jsonElement = serializeAny(value)
        jsonEncoder.encodeJsonElement(jsonElement)
    }

    private fun serializeAny(value: Any): JsonElement = when (value) {
        is Map<*, *> -> {
            val mapContents = value.entries.associate { mapEntry ->
                mapEntry.key.toString() to serializeAny(mapEntry.value!!)
            }
            JsonObject(mapContents)
        }
        is List<*> -> {
            val arrayContents = value.map { listEntry -> serializeAny(listEntry!!) }
            JsonArray(arrayContents)
        }
        is Number -> JsonPrimitive(value)
        is Boolean -> JsonPrimitive(value)
        is String -> JsonPrimitive(value)
        else -> throw RuntimeException("invalid value type being serialised[${value::class.java}]")
    }

    override fun deserialize(decoder: Decoder): Any {
        val jsonDecoder = decoder as JsonDecoder
        val element = jsonDecoder.decodeJsonElement()

        return deserializeJsonElement(element)
    }

    private fun deserializeJsonElement(element: JsonElement): Any = when (element) {
        is JsonObject -> {
            element.mapValues { deserializeJsonElement(it.value) }
        }
        is JsonArray -> {
            element.map { deserializeJsonElement(it) }
        }
        is JsonPrimitive -> element.booleanOrNull ?: element.intOrNull ?: element.floatOrNull ?: element.content
    }
}

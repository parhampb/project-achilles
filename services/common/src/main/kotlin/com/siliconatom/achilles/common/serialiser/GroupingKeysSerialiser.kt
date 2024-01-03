package com.siliconatom.achilles.common.serialiser

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.*

object GroupingKeysSerialiser: KSerializer<Any> {

    override fun serialize(encoder: Encoder, value: Any) {
        encoder.encodeString(encodeValue(value))
    }

    override fun deserialize(decoder: Decoder): Any {
        val jsonDecoder = decoder as JsonDecoder
        val element = jsonDecoder.decodeJsonElement()

        if (element !is JsonPrimitive) throw IllegalArgumentException()

        return decodeValue(element)
    }

    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("GroupingKeys", PrimitiveKind.STRING)

    fun encode(value: List<Any>): String {
        return value.joinToString(separator = ",", prefix = "[", postfix = "]") { encodeValue(it) }
    }

    fun decode(element: JsonElement): MutableList<Any> {
        if (element !is JsonArray) {
            throw RuntimeException("base element must be of type JsonArray")
        }

        return element.map {
            when(it) {
                is JsonObject -> throw IllegalArgumentException()
                is JsonArray -> throw IllegalArgumentException()
                is JsonPrimitive -> {
                    val elementValue = it
                    decodeValue(elementValue)
                }
            }
        }.toMutableList()
    }

    private fun encodeValue(value: Any): String {
        return when(value) {
            is String -> "\"$value\""
            is Boolean -> value.toString()
            is Long -> value.toString()
            is Double -> value.toString()
            else -> throw IllegalArgumentException()
        }
    }

    private fun decodeValue(value: JsonPrimitive): Any {
        return if (!value.isString) {
            value.booleanOrNull ?: value.longOrNull ?: value.doubleOrNull ?: value.content
        } else {
            value.content
        }
    }

}

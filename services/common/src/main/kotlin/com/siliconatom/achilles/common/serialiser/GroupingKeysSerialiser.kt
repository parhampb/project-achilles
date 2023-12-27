package com.siliconatom.achilles.common.serialiser

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.*

object GroupingKeysSerialiser: KSerializer<List<Any>> {

    override fun serialize(encoder: Encoder, value: List<Any>) {
        encoder.encodeString(encode(value))
    }

    override fun deserialize(decoder: Decoder): List<Any> {
        val jsonDecoder = decoder as JsonDecoder
        val element = jsonDecoder.decodeJsonElement()

        return decode(element)
    }

    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("Instant", PrimitiveKind.STRING)

    fun encode(value: List<Any>): String {
        return value.joinToString(separator = ",", prefix = "[", postfix = "]") {
            when(it) {
                is String -> "\"$it\""
                is Boolean -> it.toString()
                is Long -> it.toString()
                is Double -> it.toString()
                else -> throw IllegalArgumentException()
            }
        }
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
                    if (!elementValue.isString) {
                        elementValue.booleanOrNull ?: elementValue.longOrNull ?: elementValue.doubleOrNull ?: elementValue.content
                    } else {
                        elementValue.content
                    }
                }
            }
        }.toMutableList()
    }

}

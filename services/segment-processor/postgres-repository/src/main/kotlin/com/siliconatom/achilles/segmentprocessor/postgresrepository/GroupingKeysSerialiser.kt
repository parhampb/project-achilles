package com.siliconatom.achilles.segmentprocessor.postgresrepository

import kotlinx.serialization.json.*

object GroupingKeysSerialiser {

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

package com.siliconatom.achilles.segmentprocessor.postgresrepository

import kotlinx.serialization.json.*

object GroupingKeysSerialiser {

    fun encode(value: List<Any>): String {
        val jsonArray = buildJsonArray {
            value.forEach {
                when(it) {
                    is String -> this.add(it)
                    is Boolean -> this.add(it)
                    is Long -> this.add(it)
                    is Double -> this.add(it)
                    else -> throw IllegalArgumentException()
                }
            }
        }

        return Json.encodeToString(JsonArray.serializer(), jsonArray)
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

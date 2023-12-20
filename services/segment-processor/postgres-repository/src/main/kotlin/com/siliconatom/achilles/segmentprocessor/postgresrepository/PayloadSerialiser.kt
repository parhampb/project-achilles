package com.siliconatom.achilles.segmentprocessor.postgresrepository

import kotlinx.serialization.json.*

object PayloadSerialiser {

    fun encode(map: Map<String, Any?>): String {
        val jsonObject = buildJsonObject {
            map.entries.forEach {
                when(it.value) {
                    is String -> this.put(it.key, it.value as String)
                    is Boolean -> this.put(it.key, it.value as Boolean)
                    is Long -> this.put(it.key, it.value as Long)
                    is Double -> this.put(it.key, it.value as Double)
                    else -> throw IllegalArgumentException()
                }
            }
        }

        return Json.encodeToString(JsonObject.serializer(), jsonObject)
    }

    fun decode(element: JsonElement): MutableMap<String, Any> {
        if (element !is JsonObject) {
            throw RuntimeException("base element must be of type JsonObject")
        }

        return element.mapValues {
            when(it.value) {
                is JsonObject -> throw IllegalArgumentException()
                is JsonArray -> throw IllegalArgumentException()
                is JsonPrimitive -> {
                    val elementValue = it.value as JsonPrimitive
                    if (!elementValue.isString) {
                        elementValue.booleanOrNull ?: elementValue.longOrNull ?: elementValue.doubleOrNull ?: elementValue.content
                    } else {
                        elementValue.content
                    }
                }
            }
        }.toMutableMap()
    }

}

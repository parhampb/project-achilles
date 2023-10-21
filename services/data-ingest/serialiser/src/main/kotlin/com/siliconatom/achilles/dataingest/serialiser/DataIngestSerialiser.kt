package com.siliconatom.achilles.dataingest.serialiser

import kotlinx.serialization.json.*

object DataIngestSerialiser {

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

package com.siliconatom.achilles.dataingest.serialiser

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class DataIngestSerialiserTest {

    @Test
    fun `given json with field type of boolean, when deserialising, then field has type of boolean in map`() {
        val jsonString = """{
            "fieldA": true
        }""".trimIndent()
        val jsonElement = Json.parseToJsonElement(jsonString)

        val actual = DataIngestSerialiser.decode(jsonElement)

        val expected = mapOf(Pair("fieldA", true)) as Map<String, Any>
        assertEquals(expected, actual)
    }

    @Test
    fun `given json with field type of int, when deserialising, then field has type of int in map`() {
        val jsonString = """{
            "fieldA": 1
        }""".trimIndent()
        val jsonElement = Json.parseToJsonElement(jsonString)

        val actual = DataIngestSerialiser.decode(jsonElement)

        val expected = mapOf(Pair("fieldA", 1L)) as Map<String, Any>
        assertEquals(expected, actual)
    }

    @Test
    fun `given json with field type of float, when deserialising, then field has type of float in map`() {
        val jsonString = """{
            "fieldA": 2.5
        }""".trimIndent()
        val jsonElement = Json.parseToJsonElement(jsonString)

        val actual = DataIngestSerialiser.decode(jsonElement)

        val expected = mapOf(Pair("fieldA", 2.5)) as Map<String, Any>
        assertEquals(expected, actual)
    }

    @Test
    fun `given json with field type of string, when deserialising, then field has type of string in map`() {
        val jsonString = """{
            "fieldA": "something"
        }""".trimIndent()
        val jsonElement = Json.parseToJsonElement(jsonString)

        val actual = DataIngestSerialiser.decode(jsonElement)

        val expected = mapOf(Pair("fieldA", "something")) as Map<String, Any>
        assertEquals(expected, actual)
    }

    @Test
    fun `given json with field type of string encoded integer, when deserialising, then field has type of string in map`() {
        val jsonString = """{
            "fieldA": "1"
        }""".trimIndent()
        val jsonElement = Json.parseToJsonElement(jsonString)

        val actual = DataIngestSerialiser.decode(jsonElement)

        val expected = mapOf(Pair("fieldA", "1")) as Map<String, Any>
        assertEquals(expected, actual)
    }

}

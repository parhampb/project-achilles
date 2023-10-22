package com.siliconatom.achilles.dataingest.serialiser

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals

class DataIngestSerialiserTest {

    @Test
    fun `given empty map, when serialising, then return empty json string`() {
        val encodedJson = DataIngestSerialiser.encode(emptyMap())

        assertEquals("{}", encodedJson)
    }

    @Test
    fun `given map with string, when serialising, then return json with string format`() {
        val payload = mapOf(Pair("fieldA", "test"))

        val encodedJson = DataIngestSerialiser.encode(payload)

        assertEquals("""{"fieldA":"test"}""", encodedJson)
    }

    @Test
    fun `given map with long, when serialising, then return json with number format`() {
        val payload = mapOf(Pair("fieldA", 2L))

        val encodedJson = DataIngestSerialiser.encode(payload)

        assertEquals("""{"fieldA":2}""", encodedJson)
    }

    @Test
    fun `given map with double, when serialising, then return json with number format`() {
        val payload = mapOf(Pair("fieldA", 2.5))

        val encodedJson = DataIngestSerialiser.encode(payload)

        assertEquals("""{"fieldA":2.5}""", encodedJson)
    }

    @Test
    fun `given map with boolean, when serialising, then return json with boolean format`() {
        val payload = mapOf(Pair("fieldA", true))

        val encodedJson = DataIngestSerialiser.encode(payload)

        assertEquals("""{"fieldA":true}""", encodedJson)
    }

    @Test
    fun `given map with int, when serialising, then throw IllegalArgumentException`() {
        val payload = mapOf(Pair("fieldA", 5))

        val e = assertThrows<IllegalArgumentException> { DataIngestSerialiser.encode(payload) }
    }

    @Test
    fun `given map with float, when serialising, then throw IllegalArgumentException`() {
        val payload = mapOf(Pair("fieldA", 6.5.toFloat()))

        val e = assertThrows<IllegalArgumentException> { DataIngestSerialiser.encode(payload) }
    }

    @Test
    fun `given map with null, when serialising, then throw IllegalArgumentException`() {
        val payload = mapOf(Pair("fieldA", null))

        val e = assertThrows<IllegalArgumentException> { DataIngestSerialiser.encode(payload) }
    }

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

package com.siliconatom.achilles.common.serialiser

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals

class GroupingKeysSerialiserTest {

    @Test
    fun `given valid json list string, when decoding, then return full list`() {
        val value = """
            ["test",1,false,3.14]
        """.trim()

        val actual = Json.decodeFromString(ListSerializer(GroupingKeysSerialiser), value)

        val expected = listOf("test", 1L, false, 3.14)

        assertEquals(expected, actual)
    }

    @Test
    fun `given invalid json list string, when decoding, then throw IllegalArgumentException`() {
        val value = """
            ["test",{},false,3.14]
        """.trim()

        assertThrows<IllegalArgumentException> { Json.decodeFromString(ListSerializer(GroupingKeysSerialiser), value) }
    }

}

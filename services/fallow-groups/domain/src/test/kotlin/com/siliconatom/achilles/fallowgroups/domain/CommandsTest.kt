package com.siliconatom.achilles.fallowgroups.domain

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EmptySource
import java.util.*
import kotlin.test.assertEquals

class CreateFallowGroupCommandTest {

    @ParameterizedTest
    @EmptySource
    fun `given empty name, when create command, then throw IllegalArgumentException`(name: String) {
        val e = assertThrows<IllegalArgumentException> {
            CreateFallowGroupCommand(name, "description", segmentId = UUID.randomUUID())
        }

        assertEquals("name must be a non blank string", e.message)
    }

}

class AddToFallowGroupCommandTest {
    @Test
    fun `given empty grouping keys list, when create command, then throw IllegalArgumentException`() {
        val e = assertThrows<IllegalArgumentException> {
            AddToFallowGroupCommand(fallowGroupId = UUID.randomUUID(), segmentId = UUID.randomUUID(), groupingKeys = emptyList())
        }

        assertEquals("groupingKeys must be a non empty list", e.message)
    }
}
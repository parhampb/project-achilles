package com.siliconatom.achilles.segment.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EmptySource
import java.util.*

class CreateSegmentCommandTest {

    @ParameterizedTest
    @EmptySource
    fun `given empty name, when creating command, then throw IllegalArgumentException`(name: String) {
        val e = assertThrows<IllegalArgumentException> { CreateSegmentCommand(name, description = "") }
        assertEquals("name cannot be blank", e.message)
    }

}

class SetSegmentGroupingKeysCommandTest {

    @Test
    fun `given empty groupingKeys, when creating command, then throw IllegalArgumentException`() {
        val e = assertThrows<IllegalArgumentException> { SetSegmentGroupingKeysCommand(UUID.randomUUID(), groupingKeys = emptyList()) }
        assertEquals("groupingKeys cannot be empty", e.message)
    }

}

class AddSegmentEntryConstraintsCommandTest {

    @Test
    fun `given empty addedConstraints, when creating command, then throw IllegalArgumentException`() {
        val e = assertThrows<IllegalArgumentException> { AddSegmentEntryConstraintsCommand(UUID.randomUUID(), addedConstraints = emptyList()) }
        assertEquals("addedConstraints must be populated", e.message)
    }

}

class AddSegmentExitConstraintsCommandTest {

    @Test
    fun `given empty addedConstraints, when creating command, then throw IllegalArgumentException`() {
        val e = assertThrows<IllegalArgumentException> { AddSegmentExitConstraintsCommand(UUID.randomUUID(), addedConstraints = emptyList()) }
        assertEquals("addedConstraints must be populated", e.message)
    }

}

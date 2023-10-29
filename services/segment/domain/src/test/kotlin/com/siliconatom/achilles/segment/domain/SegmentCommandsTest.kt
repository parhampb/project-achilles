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

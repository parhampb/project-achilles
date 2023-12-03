package com.siliconatom.achilles.fallowgroups.domain

import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EmptySource
import java.util.*

class CreateFallowGroupCommandTest {

    @ParameterizedTest
    @EmptySource
    fun `given empty name, when create command, then throw IllegalArgumentException`(name: String) {
        val e = assertThrows<IllegalArgumentException> {
            CreateFallowGroupCommand(name, "description", segmentId = UUID.randomUUID())
        }
    }

}
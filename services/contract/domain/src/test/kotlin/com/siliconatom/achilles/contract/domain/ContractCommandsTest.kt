package com.siliconatom.achilles.contract.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EmptySource

class CreateContractCommandTest {

    @ParameterizedTest
    @EmptySource
    fun `given empty name, when creating command, then throw IllegalArgumentException`(name: String) {
        val e = assertThrows<IllegalArgumentException> { CreateContractCommand(name, description = "") }
        assertEquals("name cannot be blank", e.message)
    }

}

class CreateContractComputedFieldsCommandTest {

    @ParameterizedTest
    @EmptySource
    fun `given empty name, when creating command, then throw IllegalArgumentException`(name: String) {
        val e = assertThrows<IllegalArgumentException> { CreateComputedContractFieldCommand(name, description = "") }
        assertEquals("name cannot be blank", e.message)
    }

}

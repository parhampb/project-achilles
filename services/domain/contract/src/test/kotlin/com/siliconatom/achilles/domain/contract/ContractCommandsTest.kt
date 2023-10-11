package com.siliconatom.achilles.domain.contract

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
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

class ContractFieldsUpdatedCommandTest {

    @ParameterizedTest
    @EmptySource
    fun `given empty contractId, when creating command, then throw IllegalArgumentException`(contractId: String) {
        val e = assertThrows<IllegalArgumentException> { ContractFieldsUpdatedCommand(contractId, emptySet(), emptySet(), emptyMap()) }
        assertEquals("contractId cannot be blank", e.message)
    }

    @Test
    fun `given empty addedFields and empty removedFields and empty renamedFields, when creating command, then throw IllegalArgumentException`() {
        val e = assertThrows<IllegalArgumentException> {
            ContractFieldsUpdatedCommand("contractId", emptySet(), emptySet(), emptyMap()) }
        assertEquals("at-least one of addedFields, removedFields or renamedFields must be non empty", e.message)
    }
}

package com.siliconatom.achilles.domain.dataingest

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EmptySource

class IngestDataCommandTest {

    @ParameterizedTest
    @EmptySource
    fun `given empty contractId, when creating command, then throw IllegalArgumentException`(contractId: String) {
        val e = assertThrows<IllegalArgumentException> { IngestDataCommand(contractId, emptyMap()) }
        Assertions.assertEquals("contractId cannot be blank", e.message)
    }


}
package com.siliconatom.achilles.domain.contract

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import java.util.*

class ContractConfigurationTest {

    @Test
    fun `given contract with field a, when event with only field b provided, then throw IllegalArgumentException`() {
        val field = ContractField("fieldA", ContractFieldType.STRING)
        val config = generateContractWithField(field)

        val event = mapOf(Pair("fieldB", "Something"))

        assertThrows<IllegalArgumentException> { config.validateEvent(event) }
    }

    @ParameterizedTest
    @EnumSource(value = ContractFieldType::class, names = ["STRING"], mode = EnumSource.Mode.EXCLUDE)
    fun `given contract with field type string, when event with field type not matching string provided, then throw IllegalArgumentException`(fieldType: ContractFieldType) {
        val field = ContractField("fieldA", ContractFieldType.STRING)
        val config = generateContractWithField(field)

        val eventValue = when(fieldType) {
            ContractFieldType.INTEGER -> 2L
            ContractFieldType.DECIMAL -> 3.5
            else -> throw IllegalArgumentException()
        }

        val event = mapOf(Pair("fieldA", eventValue))

        assertThrows<IllegalArgumentException> { config.validateEvent(event) }
    }

    @ParameterizedTest
    @EnumSource(value = ContractFieldType::class, names = ["INTEGER"], mode = EnumSource.Mode.EXCLUDE)
    fun `given contract with field type integer, when event with field type not matching integer provided, then throw IllegalArgumentException`(fieldType: ContractFieldType) {
        val field = ContractField("fieldA", ContractFieldType.INTEGER)
        val config = generateContractWithField(field)

        val eventValue = when(fieldType) {
            ContractFieldType.STRING -> "Something"
            ContractFieldType.DECIMAL -> 3.5
            else -> throw IllegalArgumentException()
        }

        val event = mapOf(Pair("fieldA", eventValue))

        assertThrows<IllegalArgumentException> { config.validateEvent(event) }
    }

    @ParameterizedTest
    @EnumSource(value = ContractFieldType::class, names = ["DECIMAL"], mode = EnumSource.Mode.EXCLUDE)
    fun `given contract with field type decimal, when event with field type not matching decimal provided, then throw IllegalArgumentException`(fieldType: ContractFieldType) {
        val field = ContractField("fieldA", ContractFieldType.DECIMAL)
        val config = generateContractWithField(field)

        val eventValue = when(fieldType) {
            ContractFieldType.STRING -> "Something"
            ContractFieldType.INTEGER -> 3L
            else -> throw IllegalArgumentException()
        }

        val event = mapOf(Pair("fieldA", eventValue))

        assertThrows<IllegalArgumentException> { config.validateEvent(event) }
    }

    @Test
    fun `given contract with field type integer, when event with data type integer provided instead of long, then throw IllegalArgumentException`() {
        val field = ContractField("fieldA", ContractFieldType.INTEGER)
        val config = generateContractWithField(field)

        val event = mapOf(Pair("fieldA", 2))

        assertThrows<IllegalArgumentException> { config.validateEvent(event) }
    }

    @ParameterizedTest
    @EnumSource(ContractFieldType::class)
    fun `given contract with field type, when event with field type matching provided, then no exceptions thrown`(fieldType: ContractFieldType) {
        val field = ContractField("fieldA", fieldType)
        val config = generateContractWithField(field)

        val eventValue = when(fieldType) {
            ContractFieldType.STRING -> "Something"
            ContractFieldType.INTEGER -> 2L
            ContractFieldType.DECIMAL -> 3.5
        }

        val event = mapOf(Pair("fieldA", eventValue))

        assertDoesNotThrow { config.validateEvent(event) }
    }

    private fun generateContractWithField(vararg field: ContractField): ContractConfiguration {
        val contractId = UUID.randomUUID()
        val config = ContractConfiguration(contractId.toString())

        val createCommand = CreateContractCommand("name", "description")
        config.create(createCommand)

        val fieldUpdateCommand = ContractFieldsUpdatedCommand(
            contractId = contractId,
            addedFields = field.toSet(),
            removedFields = emptySet(),
            renamedFields = emptyMap(),
        )
        config.updateFields(fieldUpdateCommand)

        return config
    }

}
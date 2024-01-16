package com.siliconatom.achilles.contract.domain

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class ContractFieldTest {

    @ParameterizedTest
    @EnumSource(value = ContractFieldType::class, names = ["STRING"], mode = EnumSource.Mode.EXCLUDE)
    fun `given field type string, when event with field type not matching string provided, then throw IllegalArgumentException`(fieldType: ContractFieldType) {
        val field = ContractField("fieldA", ContractFieldType.STRING)

        val eventValue = when(fieldType) {
            ContractFieldType.INTEGER -> 2L
            ContractFieldType.DECIMAL -> 3.5
            ContractFieldType.BOOLEAN -> true
            else -> throw IllegalArgumentException()
        }

        assertThrows<IllegalArgumentException> { field.validate(eventValue) }
    }

    @ParameterizedTest
    @EnumSource(value = ContractFieldType::class, names = ["INTEGER"], mode = EnumSource.Mode.EXCLUDE)
    fun `given field type integer, when event with field type not matching integer provided, then throw IllegalArgumentException`(fieldType: ContractFieldType) {
        val field = ContractField("fieldA", ContractFieldType.INTEGER)

        val eventValue = when(fieldType) {
            ContractFieldType.STRING -> "Something"
            ContractFieldType.DECIMAL -> 3.5
            ContractFieldType.BOOLEAN -> true
            else -> throw IllegalArgumentException()
        }

        assertThrows<IllegalArgumentException> { field.validate(eventValue) }
    }

    @ParameterizedTest
    @EnumSource(value = ContractFieldType::class, names = ["DECIMAL"], mode = EnumSource.Mode.EXCLUDE)
    fun `given field type decimal, when event with field type not matching decimal provided, then throw IllegalArgumentException`(fieldType: ContractFieldType) {
        val field = ContractField("fieldA", ContractFieldType.DECIMAL)

        val eventValue = when(fieldType) {
            ContractFieldType.STRING -> "Something"
            ContractFieldType.INTEGER -> 3L
            ContractFieldType.BOOLEAN -> true
            else -> throw IllegalArgumentException()
        }

        assertThrows<IllegalArgumentException> { field.validate(eventValue) }
    }

    @ParameterizedTest
    @EnumSource(value = ContractFieldType::class, names = ["BOOLEAN"], mode = EnumSource.Mode.EXCLUDE)
    fun `given field type boolean, when event with field type not matching boolean provided, then throw IllegalArgumentException`(fieldType: ContractFieldType) {
        val field = ContractField("fieldA", ContractFieldType.BOOLEAN)

        val eventValue = when(fieldType) {
            ContractFieldType.STRING -> "Something"
            ContractFieldType.INTEGER -> 3L
            ContractFieldType.DECIMAL -> 3.14
            else -> throw IllegalArgumentException()
        }

        assertThrows<IllegalArgumentException> { field.validate(eventValue) }
    }

    @Test
    fun `given field type integer, when event with data type integer provided instead of long, then throw IllegalArgumentException`() {
        val field = ContractField("fieldA", ContractFieldType.INTEGER)

        assertThrows<IllegalArgumentException> { field.validate(2) }
    }

    @ParameterizedTest
    @EnumSource(ContractFieldType::class)
    fun `given field type, when event with field type matching provided, then no exceptions thrown`(fieldType: ContractFieldType) {
        val field = ContractField("fieldA", fieldType)

        val eventValue = when(fieldType) {
            ContractFieldType.STRING -> "Something"
            ContractFieldType.INTEGER -> 2L
            ContractFieldType.DECIMAL -> 3.5
            ContractFieldType.BOOLEAN -> true
        }

        assertDoesNotThrow { field.validate(eventValue) }
    }

}

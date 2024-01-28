package com.siliconatom.achilles.dataingest.domain

import com.siliconatom.achilles.contract.domain.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import java.util.*

class ContractValidationServiceTest {

    private lateinit var contractReadModel: InMemoryContractRMRepository
    private lateinit var contractValidationService: ContractValidationService

    private val contractId = UUID.randomUUID()

    @BeforeEach
    fun setup() {
        contractReadModel = InMemoryContractRMRepository()
        contractValidationService = ContractValidationService(contractReadModel)
    }

    @Test
    fun `given contract with field a, when event with only field b provided, then throw IllegalArgumentException`() {
        val field = ContractField("fieldA", ContractFieldType.STRING)
        generateContractWithField(field)

        val event = mapOf(Pair("fieldB", "Something"))

        assertThrows<IllegalArgumentException> { contractValidationService.validate(contractId, event) }
    }

    @ParameterizedTest
    @EnumSource(value = ContractFieldType::class, names = ["STRING"], mode = EnumSource.Mode.EXCLUDE)
    fun `given contract with field type string, when event with field type not matching string provided, then throw IllegalArgumentException`(fieldType: ContractFieldType) {
        val field = ContractField("fieldA", ContractFieldType.STRING)
        generateContractWithField(field)

        val eventValue = when(fieldType) {
            ContractFieldType.INTEGER -> 2L
            ContractFieldType.DECIMAL -> 3.5
            ContractFieldType.BOOLEAN -> true
            else -> throw IllegalArgumentException()
        }

        val event = mapOf(Pair("fieldA", eventValue))

        assertThrows<IllegalArgumentException> { contractValidationService.validate(contractId, event) }
    }

    @ParameterizedTest
    @EnumSource(value = ContractFieldType::class, names = ["INTEGER"], mode = EnumSource.Mode.EXCLUDE)
    fun `given contract with field type integer, when event with field type not matching integer provided, then throw IllegalArgumentException`(fieldType: ContractFieldType) {
        val field = ContractField("fieldA", ContractFieldType.INTEGER)
        generateContractWithField(field)

        val eventValue = when(fieldType) {
            ContractFieldType.STRING -> "Something"
            ContractFieldType.DECIMAL -> 3.5
            ContractFieldType.BOOLEAN -> true
            else -> throw IllegalArgumentException()
        }

        val event = mapOf(Pair("fieldA", eventValue))

        assertThrows<IllegalArgumentException> { contractValidationService.validate(contractId, event) }
    }

    @ParameterizedTest
    @EnumSource(value = ContractFieldType::class, names = ["DECIMAL"], mode = EnumSource.Mode.EXCLUDE)
    fun `given contract with field type decimal, when event with field type not matching decimal provided, then throw IllegalArgumentException`(fieldType: ContractFieldType) {
        val field = ContractField("fieldA", ContractFieldType.DECIMAL)
        generateContractWithField(field)

        val eventValue = when(fieldType) {
            ContractFieldType.STRING -> "Something"
            ContractFieldType.INTEGER -> 3L
            ContractFieldType.BOOLEAN -> true
            else -> throw IllegalArgumentException()
        }

        val event = mapOf(Pair("fieldA", eventValue))

        assertThrows<IllegalArgumentException> { contractValidationService.validate(contractId, event) }
    }

    @Test
    fun `given contract with field type integer, when event with data type integer provided instead of long, then throw IllegalArgumentException`() {
        val field = ContractField("fieldA", ContractFieldType.INTEGER)
        generateContractWithField(field)

        val event = mapOf(Pair("fieldA", 2))

        assertThrows<IllegalArgumentException> { contractValidationService.validate(contractId, event) }
    }

    @ParameterizedTest
    @EnumSource(ContractFieldType::class)
    fun `given contract with field type, when event with field type matching provided, then no exceptions thrown`(fieldType: ContractFieldType) {
        val field = ContractField("fieldA", fieldType)
        generateContractWithField(field)

        val eventValue = when(fieldType) {
            ContractFieldType.STRING -> "Something"
            ContractFieldType.INTEGER -> 2L
            ContractFieldType.DECIMAL -> 3.5
            ContractFieldType.BOOLEAN -> true
        }

        val event = mapOf(Pair("fieldA", eventValue))

        assertDoesNotThrow { contractValidationService.validate(contractId, event) }
    }

    @ParameterizedTest
    @EnumSource(value = ContractFieldType::class, names = ["BOOLEAN"], mode = EnumSource.Mode.EXCLUDE)
    fun `given contract with field type boolean, when event with field type not matching string provided, then throw IllegalArgumentException`(fieldType: ContractFieldType) {
        val field = ContractField("fieldA", ContractFieldType.BOOLEAN)
        generateContractWithField(field)

        val eventValue = when(fieldType) {
            ContractFieldType.STRING -> "Something"
            ContractFieldType.INTEGER -> 2L
            ContractFieldType.DECIMAL -> 3.5
            else -> throw IllegalArgumentException()
        }

        val event = mapOf(Pair("fieldA", eventValue))

        assertThrows<IllegalArgumentException> { contractValidationService.validate(contractId, event) }
    }

    private fun generateContractWithField(vararg field: ContractField) {
        val contract = Contract(
            contractId,
            "name",
            "description",
            field.toSet(),
        )
        contractReadModel.setRMContract(contract)
    }

}
package com.siliconatom.achilles.computedcontractfieldprocessor.domain

import com.siliconatom.achilles.contract.domain.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.*
import kotlin.test.assertEquals

class CommandHandlerTest {

    private lateinit var commandHandler: CommandHandler
    private lateinit var computedContractValueRepository: InMemoryComputedContractFieldValueRepository
    private lateinit var computedContractReadModel: InMemoryMappedComputedContractFieldRMRepository

    private val contractId = UUID.randomUUID()

    private val computedContractFieldId = UUID.randomUUID()
    private val computedContractField1 = MappedComputedContractField(
        computedContractFieldId,
        contractId,
        field = ContractField(
            name = "fieldA",
            type = ContractFieldType.STRING,
        ),
        priority = 1u
    )

    private val computedContractField2 = MappedComputedContractField(
        computedContractFieldId,
        contractId,
        field = ContractField(
            name = "fieldB",
            type = ContractFieldType.STRING,
        ),
        priority = 2u
    )

    @BeforeEach
    fun setUp() {
        computedContractValueRepository = InMemoryComputedContractFieldValueRepository()
        computedContractReadModel = InMemoryMappedComputedContractFieldRMRepository()

        commandHandler = CommandHandler(
            computedContractReadModel,
            computedContractValueRepository,
        )

        computedContractReadModel.mapContractField(computedContractField1)
    }

    @Test
    fun `given no fields exist, when handling event, then do nothing`() {
        val anotherContractId = UUID.randomUUID()
        val command = ProcessEventCommand(anotherContractId, mapOf(
            Pair("fieldA", "valueA"),
        ))

        commandHandler.handle(command)

        assertEquals(0, computedContractValueRepository.getAllFieldValues().size)
    }

    @Test
    fun `given no field values, when handling event, then add new event`() {
        val command = ProcessEventCommand(contractId, mapOf(
            Pair("fieldA", "valueA"),
        ))

        commandHandler.handle(command)

        assertEquals(createComputedContractValueFromMapped(computedContractField1, "valueA"), computedContractValueRepository.getContractFieldValue(computedContractFieldId))
    }

    @Test
    fun `given field values, when handling event with lower priority, then do nothing`() {
        computedContractReadModel.mapContractField(computedContractField2)
        setComputedContractValue(computedContractField2, "valueB")

        val command = ProcessEventCommand(contractId, mapOf(
            Pair("fieldA", "valueA"),
        ))

        commandHandler.handle(command)

        assertEquals(createComputedContractValueFromMapped(computedContractField2, "valueB"), computedContractValueRepository.getContractFieldValue(computedContractFieldId))
    }

    @Test
    fun `given field values, when handling event with higher priority, then add new event`() {
        computedContractReadModel.mapContractField(computedContractField2)
        setComputedContractValue(computedContractField1, "valueA")

        val command = ProcessEventCommand(contractId, mapOf(
            Pair("fieldB", "valueB"),
        ))

        commandHandler.handle(command)

        assertEquals(createComputedContractValueFromMapped(computedContractField2, "valueB"), computedContractValueRepository.getContractFieldValue(computedContractFieldId))
    }

    @Test
    fun `given field values, when handling event with equal priority, then add new event`() {
        val computedContractField3 = computedContractField1.copy(
            field = ContractField(
                name = "fieldC",
                type = ContractFieldType.STRING,
            ),
        )
        computedContractReadModel.mapContractField(computedContractField3)
        setComputedContractValue(computedContractField1, "valueA")

        val command = ProcessEventCommand(contractId, mapOf(
            Pair("fieldC", "valueC"),
        ))

        commandHandler.handle(command)

        assertEquals(createComputedContractValueFromMapped(computedContractField3, "valueC"), computedContractValueRepository.getContractFieldValue(computedContractFieldId))
    }

    @Test
    fun `given no field values, when multiple fields match event, then only save value with highest priority`() {
        computedContractReadModel.clearMappings()
        computedContractReadModel.mapContractField(computedContractField2)
        computedContractReadModel.mapContractField(computedContractField1)

        val command = ProcessEventCommand(contractId, mapOf(
            Pair("fieldB", "valueB"),
            Pair("fieldA", "valueA"),
        ))

        commandHandler.handle(command)

        assertEquals(createComputedContractValueFromMapped(computedContractField2, "valueB"), computedContractValueRepository.getContractFieldValue(computedContractFieldId))
    }

    @Test
    fun `given field values, when multiple fields match event, then only save value with highest priority`() {
        computedContractReadModel.clearMappings()
        computedContractReadModel.mapContractField(computedContractField2)
        computedContractReadModel.mapContractField(computedContractField1)
        setComputedContractValue(computedContractField1, "valueC")

        val command = ProcessEventCommand(contractId, mapOf(
            Pair("fieldB", "valueB"),
            Pair("fieldA", "valueA"),
        ))

        commandHandler.handle(command)

        assertEquals(createComputedContractValueFromMapped(computedContractField2, "valueB"), computedContractValueRepository.getContractFieldValue(computedContractFieldId))
    }

    private fun createComputedContractValueFromMapped(mappedField: MappedComputedContractField, value: Any): MappedComputedContractFieldValue {
        return MappedComputedContractFieldValue(
            mappedField.computedContractFieldId,
            mappedField.contractId,
            mappedField.field,
            mappedField.priority,
            value,
        )
    }

    private fun setComputedContractValue(mappedField: MappedComputedContractField, value: Any) {
        computedContractValueRepository.setContractFieldValue(
            MappedComputedContractFieldValue(
                mappedField.computedContractFieldId,
                mappedField.contractId,
                mappedField.field,
                mappedField.priority,
                value,
            )
        )
    }

}

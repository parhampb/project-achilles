package com.siliconatom.achilles.dataingest.domain

import com.siliconatom.achilles.contract.domain.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.*
import kotlin.test.assertEquals

class DataIngestionCommandHandlerTest {

    private lateinit var ingestStore: InMemoryDataIngestionRepository
    private lateinit var contractReadModel: InMemoryContractRMRepository
    private lateinit var commandHandler: DataIngestionCommandHandler<Int>

    private val contractId = UUID.randomUUID()

    private val defaultContract = Contract(
        contractId,
        "name",
        "description",
        fields = emptySet(),
    )

    @BeforeEach
    fun setup() {
        ingestStore = InMemoryDataIngestionRepository()
        contractReadModel = InMemoryContractRMRepository()
        val contractValidationService = ContractValidationService(contractReadModel)
        commandHandler = DataIngestionCommandHandler(ingestStore, contractValidationService)
    }

    @Test
    fun `given contract does not exist, when IngestDataCommand supplied, then throw IllegalArgumentError`() {
        val command = IngestDataCommand(contractId, emptyMap())

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given contract does exist, when IngestDataCommand supplied, then data ingested`() {
        contractReadModel.setRMContract(defaultContract.copy(
            fields = setOf(ContractField("fieldA", ContractFieldType.INTEGER)),
        ))

        val command = IngestDataCommand(contractId, mapOf(Pair("fieldA", 2L)))

        commandHandler.handle(command)

        val expected = listOf(ContractEvent(contractId, mapOf(Pair("fieldA", 2L))))
        assertEquals(expected, ingestStore.getEvents())
    }

    @Test
    fun `given contract does exist, when bad event payload supplied (key), then throw IllegalArgumentException`() {
        contractReadModel.setRMContract(defaultContract.copy(
            fields = setOf(ContractField("fieldA", ContractFieldType.INTEGER)),
        ))

        val command = IngestDataCommand(contractId, mapOf(Pair("fieldB", 2L)))

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given contract does exist, when bad event payload supplied (value), then throw IllegalArgumentException`() {
        contractReadModel.setRMContract(defaultContract.copy(
            fields = setOf(ContractField("fieldA", ContractFieldType.INTEGER)),
        ))

        val command = IngestDataCommand(contractId, mapOf(Pair("fieldA", "bad string")))

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given computed contract, when data ingest computed command is supplied, then data is ingested`() {
        val command = IngestComputedDataCommand(contractId, "some_value")

        commandHandler.handle(command)

        val expected = listOf(ContractEvent(contractId, mapOf(Pair("value", "some_value"))))
        assertEquals(expected, ingestStore.getEvents())
    }

}

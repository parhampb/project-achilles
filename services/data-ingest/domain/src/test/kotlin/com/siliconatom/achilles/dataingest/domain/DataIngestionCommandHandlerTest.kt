package com.siliconatom.achilles.dataingest.domain

import com.siliconatom.achilles.contract.domain.*
import com.siliconatom.achilles.eventstore.api.InMemoryEventStore
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.*
import kotlin.test.assertEquals

class DataIngestionCommandHandlerTest {

    private lateinit var eventStore: InMemoryEventStore
    private lateinit var ingestStore: InMemoryDataIngestionRepository
    private lateinit var contractRepository: DataIngestionContractRepository<Int>
    private lateinit var commandHandler: DataIngestionCommandHandler<Int, Int>

    private val contractId = UUID.randomUUID()

    @BeforeEach
    fun setup() {
        eventStore = InMemoryEventStore()
        ingestStore = InMemoryDataIngestionRepository()
        contractRepository = DataIngestionContractRepository(eventStore)
        commandHandler = DataIngestionCommandHandler(contractRepository, ingestStore)
    }

    @Test
    fun `given contract does not exist, when IngestDataCommand supplied, then throw IllegalArgumentError`() {
        val command = IngestDataCommand(contractId, emptyMap())

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given contract does exist, when IngestDataCommand supplied, then data ingested`() {
        val config = ContractConfiguration(contractId.toString())
        config.create(CreateContractCommand("name", "description"))
        config.updateFields(ContractFieldsUpdatedCommand(
            contractId,
            addedFields = setOf(ContractField("fieldA", ContractFieldType.INTEGER)),
            removedFields = emptySet(),
            renamedFields = emptyMap(),
        ))
        eventStore.append(CONTRACT_STREAM, config.id, config.getUnpublishedEvents())

        val command = IngestDataCommand(contractId, mapOf(Pair("fieldA", 2L)))

        commandHandler.handle(command)

        val expected = listOf(ContractEvent(contractId, mapOf(Pair("fieldA", 2L))))
        assertEquals(expected, ingestStore.getEvents())
    }

    @Test
    fun `given contract does exist, when bad event payload supplied (key), then throw IllegalArgumentException`() {
        val config = ContractConfiguration(contractId.toString())
        config.create(CreateContractCommand("name", "description"))
        config.updateFields(ContractFieldsUpdatedCommand(
            contractId,
            addedFields = setOf(ContractField("fieldA", ContractFieldType.INTEGER)),
            removedFields = emptySet(),
            renamedFields = emptyMap(),
        ))
        eventStore.append(CONTRACT_STREAM, config.id, config.getUnpublishedEvents())

        val command = IngestDataCommand(contractId, mapOf(Pair("fieldB", 2L)))

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given contract does exist, when bad event payload supplied (value), then throw IllegalArgumentException`() {
        val config = ContractConfiguration(contractId.toString())
        config.create(CreateContractCommand("name", "description"))
        config.updateFields(ContractFieldsUpdatedCommand(
            contractId,
            addedFields = setOf(ContractField("fieldA", ContractFieldType.INTEGER)),
            removedFields = emptySet(),
            renamedFields = emptyMap(),
        ))
        eventStore.append(CONTRACT_STREAM, config.id, config.getUnpublishedEvents())

        val command = IngestDataCommand(contractId, mapOf(Pair("fieldA", "bad string")))

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

}

package com.siliconatom.achilles.contract.domain

import com.siliconatom.achilles.common.FakeIdGeneratorService
import com.siliconatom.achilles.common.FakeTimeService
import com.siliconatom.achilles.eventstore.api.GenericEventEnvelope
import com.siliconatom.achilles.eventstore.api.InMemoryEventStore
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant
import java.util.*
import kotlin.test.assertEquals

class ContractCommandHandlerTest {

    private lateinit var eventStore: InMemoryEventStore
    private lateinit var commandHandler: ContractCommandHandler<Int>
    private val timeService = FakeTimeService(Instant.now())
    private val idGeneratorService = FakeIdGeneratorService(UUID.randomUUID())
    private val contractId = idGeneratorService.generate()
    private val contractName = "name"
    private val contractDescription = "description"

    @BeforeEach
    fun setup() {
        eventStore = InMemoryEventStore()
        val contractRepository = ContractRepository(eventStore, timeService)
        val computedContractFieldRepository = ComputedContractFieldRepository(eventStore, timeService)
        commandHandler = ContractCommandHandler(contractRepository, computedContractFieldRepository, idGeneratorService)
    }

    @Nested
    inner class ContractTest {
        @Test
        fun `given no events, when create command supplied, then raise ContractCreatedEvent and Id returned`() {
            val command = CreateContractCommand("name", "description")

            val id = commandHandler.handle(command)

            val expectedEventPayloads = listOf(
                ContractCreatedEvent("name", "description"),
            )

            assertEquals(expectedEventPayloads, eventStore.getAllPayloads())
            assertEquals(contractId, id)
        }

        @Test
        fun `given no events, when update command supplied, then throw IllegalArgumentException`() {
            val command = ContractFieldsUpdatedCommand(contractId, addedFields = emptySet(), removedFields = emptySet(), renamedFields = emptyMap())

            val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
        }

        @Test
        fun `given new contract, when update command supplied with only added fields, then raise ContractFieldsAddedEvent`() {
            eventStore.append(
                CONTRACT_STREAM, contractId.toString(), listOf(
                    GenericEventEnvelope(ContractEvents.CREATE_CONTRACT_EVENT.name, version = 1u, ContractCreatedEvent(contractName, contractDescription)),
                ))

            val command = ContractFieldsUpdatedCommand(
                contractId,
                addedFields = setOf(ContractField("field1", ContractFieldType.STRING)),
                removedFields = emptySet(),
                renamedFields = emptyMap(),
            )

            commandHandler.handle(command)

            val expectedPayloads = listOf(
                ContractCreatedEvent(contractName, contractDescription),
                ContractFieldsAddedEvent(setOf(ContractField("field1", ContractFieldType.STRING))),
            )

            assertEquals(expectedPayloads, eventStore.getAllPayloads())
        }

        @Test
        fun `given contract with field a, when update command supplied with removal of field a and b, then throw IllegalArgumentException`() {
            eventStore.append(
                CONTRACT_STREAM, contractId.toString(), listOf(
                    GenericEventEnvelope(ContractEvents.CREATE_CONTRACT_EVENT.name, version = 1u, ContractCreatedEvent(contractName, contractDescription)),
                    GenericEventEnvelope(
                        ContractEvents.CONTRACT_FIELDS_ADDED_EVENT.name, version = 2u, ContractFieldsAddedEvent(setOf(
                            ContractField("fieldA", ContractFieldType.STRING),
                        )),),
                ))

            val command = ContractFieldsUpdatedCommand(
                contractId,
                addedFields = emptySet(),
                removedFields = setOf("fieldA", "fieldB"),
                renamedFields = emptyMap(),
            )

            val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
        }

        @Test
        fun `given contract with field a and b, when update command supplied with removal of field a, then raise ContractFieldsRemovedEvent`() {
            eventStore.append(
                CONTRACT_STREAM, contractId.toString(), listOf(
                    GenericEventEnvelope(ContractEvents.CREATE_CONTRACT_EVENT.name, version = 1u, ContractCreatedEvent(contractName, contractDescription)),
                    GenericEventEnvelope(
                        ContractEvents.CONTRACT_FIELDS_ADDED_EVENT.name, version = 2u, ContractFieldsAddedEvent(setOf(
                            ContractField("fieldA", ContractFieldType.STRING),
                            ContractField("fieldB", ContractFieldType.STRING),
                        )),),
                ))

            val command = ContractFieldsUpdatedCommand(
                contractId,
                addedFields = emptySet(),
                removedFields = setOf("fieldA"),
                renamedFields = emptyMap(),
            )

            commandHandler.handle(command)

            val expectedPayloads = listOf(
                ContractCreatedEvent(contractName, contractDescription),
                ContractFieldsAddedEvent(setOf(
                    ContractField("fieldA", ContractFieldType.STRING),
                    ContractField("fieldB", ContractFieldType.STRING),
                )),
                ContractFieldsRemovedEvent(setOf(
                    ContractField("fieldA", ContractFieldType.STRING),
                )),
            )

            assertEquals(expectedPayloads, eventStore.getAllPayloads())
        }

        @Test
        fun `given new contract, when update command supplied with add fields a and b, and a and b have the same name but different types, then throw IllegalArgumentException`() {
            eventStore.append(
                CONTRACT_STREAM, contractId.toString(), listOf(
                    GenericEventEnvelope(ContractEvents.CREATE_CONTRACT_EVENT.name, version = 1u, ContractCreatedEvent(contractName, contractDescription)),
                ))

            val command = ContractFieldsUpdatedCommand(
                contractId,
                addedFields = setOf(
                    ContractField("fieldA", ContractFieldType.STRING),
                    ContractField("fieldA", ContractFieldType.INTEGER),
                ),
                removedFields = emptySet(),
                renamedFields = emptyMap(),
            )

            val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
        }

        @Test
        fun `given contract with field a, when update command supplied with add field a, then throw IllegalArgumentException`() {
            eventStore.append(
                CONTRACT_STREAM, contractId.toString(), listOf(
                    GenericEventEnvelope(ContractEvents.CREATE_CONTRACT_EVENT.name, version = 1u, ContractCreatedEvent(contractName, contractDescription)),
                    GenericEventEnvelope(
                        ContractEvents.CONTRACT_FIELDS_ADDED_EVENT.name, version = 2u, ContractFieldsAddedEvent(setOf(
                            ContractField("fieldA", ContractFieldType.STRING),
                        )),),
                ))

            val command = ContractFieldsUpdatedCommand(
                contractId,
                addedFields = setOf(
                    ContractField("fieldA", ContractFieldType.INTEGER),
                ),
                removedFields = emptySet(),
                renamedFields = emptyMap(),
            )

            val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
        }

        @Test
        fun `given contract with field a, when update command supplied with rename of field a and b, then throw IllegalArgumentException`() {
            eventStore.append(
                CONTRACT_STREAM, contractId.toString(), listOf(
                    GenericEventEnvelope(ContractEvents.CREATE_CONTRACT_EVENT.name, version = 1u, ContractCreatedEvent(contractName, contractDescription)),
                    GenericEventEnvelope(
                        ContractEvents.CONTRACT_FIELDS_ADDED_EVENT.name, version = 2u, ContractFieldsAddedEvent(setOf(
                            ContractField("fieldA", ContractFieldType.STRING),
                        )),),
                ))

            val command = ContractFieldsUpdatedCommand(
                contractId,
                addedFields = emptySet(),
                removedFields = emptySet(),
                renamedFields = mapOf(Pair("fieldA", "field1"), Pair("fieldB", "field2")),
            )

            val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
        }

        @Test
        fun `given contract with field a and b, when update command supplied with rename of a to b, then throw IllegalArgumentException`() {
            eventStore.append(
                CONTRACT_STREAM, contractId.toString(), listOf(
                    GenericEventEnvelope(ContractEvents.CREATE_CONTRACT_EVENT.name, version = 1u, ContractCreatedEvent(contractName, contractDescription)),
                    GenericEventEnvelope(
                        ContractEvents.CONTRACT_FIELDS_ADDED_EVENT.name, version = 2u, ContractFieldsAddedEvent(setOf(
                            ContractField("fieldA", ContractFieldType.STRING),
                            ContractField("fieldB", ContractFieldType.STRING),
                        )),),
                ))

            val command = ContractFieldsUpdatedCommand(
                contractId,
                addedFields = emptySet(),
                removedFields = emptySet(),
                renamedFields = mapOf(Pair("fieldA", "fieldB")),
            )

            val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
        }

        @Test
        fun `given contract with field a, when update command supplied with rename of a to b, then raise ContractFieldsRenamedEvent`() {
            eventStore.append(
                CONTRACT_STREAM, contractId.toString(), listOf(
                    GenericEventEnvelope(ContractEvents.CREATE_CONTRACT_EVENT.name, version = 1u, ContractCreatedEvent(contractName, contractDescription)),
                    GenericEventEnvelope(
                        ContractEvents.CONTRACT_FIELDS_ADDED_EVENT.name, version = 2u, ContractFieldsAddedEvent(setOf(
                            ContractField("fieldA", ContractFieldType.STRING),
                        )),),
                ))

            val command = ContractFieldsUpdatedCommand(
                contractId,
                addedFields = emptySet(),
                removedFields = emptySet(),
                renamedFields = mapOf(Pair("fieldA", "fieldB")),
            )

            commandHandler.handle(command)

            val expectedPayloads = listOf(
                ContractCreatedEvent(contractName, contractDescription),
                ContractFieldsAddedEvent(setOf(
                    ContractField("fieldA", ContractFieldType.STRING),
                )),
                ContractFieldsRenamedEvent(setOf(
                    RenamedField(
                        from = ContractField("fieldA", ContractFieldType.STRING),
                        to = ContractField("fieldB", ContractFieldType.STRING),
                    ),
                )),
            )

            assertEquals(expectedPayloads, eventStore.getAllPayloads())
        }
    }

    @Nested
    inner class ContractComputedFieldsFieldTest {
        @Test
        fun `given no events, when create command supplied, then raise ComputedContractFieldCreatedEvent and Id returned`() {
            val command = CreateComputedContractFieldCommand("name", "description")

            val id = commandHandler.handle(command)

            val expectedEventPayloads = listOf(
                ComputedContractFieldCreatedEvent("name", "description"),
            )

            assertEquals(expectedEventPayloads, eventStore.getAllPayloads())
            assertEquals(contractId, id)
        }

        @Test
        fun `given no events, when assign command supplied, then throw IllegalArgumentException`() {
            val command = AssignComputedContractFieldsCommand(
                contractId,
                fields = setOf(
                    ComputedContractField(
                        contractId.toString(),
                        ContractField(
                            "contractFieldId",
                            ContractFieldType.STRING,
                        ),
                        priority = 100u
                    )
                )
            )

            val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
        }

        @Test
        fun `given computed contract field created, when assign command supplied, then raise multiple ComputedContractFieldAssignedEvents`() {
            eventStore.append(COMPUTED_CONTRACT_FIELD_STREAM, contractId.toString(), listOf(
                GenericEventEnvelope(ComputedContractFieldEvents.CREATE_COMPUTED_CONTRACT_FIELD_EVENT.name, version = 1u, ComputedContractFieldCreatedEvent(contractName, contractDescription)),
            ))

            val command = AssignComputedContractFieldsCommand(
                contractId,
                fields = setOf(
                    ComputedContractField(
                        contractId.toString(),
                        ContractField(
                            "contractFieldId1",
                            ContractFieldType.STRING,
                        ),
                        priority = 100u,
                    ),
                    ComputedContractField(
                        contractId.toString(),
                        ContractField(
                            "contractFieldId2",
                            ContractFieldType.STRING,
                        ),
                        priority = 200u,
                    ),
                )
            )

            commandHandler.handle(command)

            val expectedEventPayloads = listOf(
                ComputedContractFieldCreatedEvent(contractName, contractDescription),
                ComputedContractFieldAssignedEvent(contractId.toString(), ContractField("contractFieldId1", ContractFieldType.STRING), priority = 100u),
                ComputedContractFieldAssignedEvent(contractId.toString(), ContractField("contractFieldId2", ContractFieldType.STRING), priority = 200u),
            )

            assertEquals(expectedEventPayloads, eventStore.getAllPayloads())
        }
    }

}

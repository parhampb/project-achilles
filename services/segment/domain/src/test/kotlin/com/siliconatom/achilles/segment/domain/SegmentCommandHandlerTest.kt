package com.siliconatom.achilles.segment.domain

import com.siliconatom.achilles.common.FakeIdGeneratorService
import com.siliconatom.achilles.common.FakeTimeService
import com.siliconatom.achilles.contract.domain.*
import com.siliconatom.achilles.eventstore.api.GenericEventEnvelope
import com.siliconatom.achilles.eventstore.api.InMemoryEventStore
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant
import java.util.*
import kotlin.test.assertEquals

class SegmentCommandHandlerTest {

    private lateinit var eventStore: InMemoryEventStore
    private lateinit var commandHandler: SegmentCommandHandler<Int>
    private val timeService = FakeTimeService(Instant.now())
    private val idGeneratorService = FakeIdGeneratorService(UUID.randomUUID())
    private val segmentId = idGeneratorService.generate()
    private val segmentName = "name"
    private val segmentDescription = "description"
    private val groupingKeys = listOf(SegmentGroupingKey(ContractField("fieldA", ContractFieldType.STRING)))
    private val constraint = SegmentConstraint("contractId", ContractField("fieldA", ContractFieldType.STRING), SegmentConstraintOperator.EQUAL, "something")

    @BeforeEach
    fun setup() {
        eventStore = InMemoryEventStore()
        val repository = SegmentRepository(eventStore, timeService)
        commandHandler = SegmentCommandHandler(repository, idGeneratorService)
    }

    @Test
    fun `given no events, when create command supplied, then raise SegmentCreatedEvent and Id returned`() {
        val command = CreateSegmentCommand(segmentName, segmentDescription)

        val id = commandHandler.handle(command)

        val expectedEventPayloads = listOf(
            SegmentCreatedEvent(segmentName, segmentDescription),
        )

        assertEquals(expectedEventPayloads, eventStore.getAllPayloads())
        assertEquals(segmentId, id)
    }

    @Test
    fun `given no events, when set grouping keys command supplied, then throw IllegalArgumentException`() {
        val command = SetSegmentGroupingKeysCommand(segmentId, groupingKeys)

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given segment exists, when set grouping keys command supplied, then raise SegmentGroupingKeyAddedEvent`() {
        eventStore.append(
            SEGMENT_STREAM, segmentId.toString(), listOf(
                GenericEventEnvelope(SegmentEvents.CREATE_SEGMENT_EVENT.name, version = 1u, SegmentCreatedEvent(segmentName, segmentDescription)),
            )
        )

        val command = SetSegmentGroupingKeysCommand(segmentId, groupingKeys)

        commandHandler.handle(command)

        val expectedEventPayloads = listOf(
            SegmentCreatedEvent(segmentName, segmentDescription),
            SegmentGroupingKeyAddedEvent(groupingKeys),
        )

        assertEquals(expectedEventPayloads, eventStore.getAllPayloads())
    }

    @Test
    fun `given segment exists with grouping keys, when set grouping keys command supplied, then throw IllegalArgumentException`() {
        eventStore.append(
            SEGMENT_STREAM, segmentId.toString(), listOf(
                GenericEventEnvelope(SegmentEvents.CREATE_SEGMENT_EVENT.name, version = 1u, SegmentCreatedEvent(segmentName, segmentDescription)),
                GenericEventEnvelope(SegmentEvents.GROUPING_KEY_ADDED_EVENT.name, version = 2u, SegmentGroupingKeyAddedEvent(groupingKeys)),
            )
        )
        val command = SetSegmentGroupingKeysCommand(segmentId, groupingKeys)

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given no events, when update segment constraints command supplied, then throw IllegalArgumentException`() {
        val command = AddSegmentEntryConstraintsCommand(segmentId, addedConstraints = listOf(constraint))

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given segment exists with no grouping keys, when update segment constraints command supplied, then throw IllegalArgumentException`() {
        eventStore.append(
            SEGMENT_STREAM, segmentId.toString(), listOf(
                GenericEventEnvelope(SegmentEvents.CREATE_SEGMENT_EVENT.name, version = 1u, SegmentCreatedEvent(segmentName, segmentDescription)),
            )
        )

        val command = AddSegmentEntryConstraintsCommand(segmentId, addedConstraints = listOf(constraint))

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given segment exists, when update segment constraints command supplied, then raise SegmentAddConstraintEvent`() {
        eventStore.append(
            SEGMENT_STREAM, segmentId.toString(), listOf(
                GenericEventEnvelope(SegmentEvents.CREATE_SEGMENT_EVENT.name, version = 1u, SegmentCreatedEvent(segmentName, segmentDescription)),
                GenericEventEnvelope(SegmentEvents.GROUPING_KEY_ADDED_EVENT.name, version = 2u, SegmentGroupingKeyAddedEvent(groupingKeys)),
            )
        )

        val command = AddSegmentEntryConstraintsCommand(segmentId, addedConstraints = listOf(constraint))

        commandHandler.handle(command)

        val expectedEventPayloads = listOf(
            SegmentCreatedEvent(segmentName, segmentDescription),
            SegmentGroupingKeyAddedEvent(groupingKeys),
            SegmentAddEntryConstraintEvent(constraint),
        )

        assertEquals(expectedEventPayloads, eventStore.getAllPayloads())
    }

    @Test
    fun `given segment exists, when update segment constraints command supplied with multiple added constraints, then raise multiple SegmentAddConstraintEvent`() {
        eventStore.append(
            SEGMENT_STREAM, segmentId.toString(), listOf(
                GenericEventEnvelope(SegmentEvents.CREATE_SEGMENT_EVENT.name, version = 1u, SegmentCreatedEvent(segmentName, segmentDescription)),
                GenericEventEnvelope(SegmentEvents.GROUPING_KEY_ADDED_EVENT.name, version = 2u, SegmentGroupingKeyAddedEvent(groupingKeys)),
            )
        )

        val secondConstraint = SegmentConstraint("contractId", ContractField("fieldB", ContractFieldType.STRING), SegmentConstraintOperator.EQUAL, "something else")

        val command = AddSegmentEntryConstraintsCommand(segmentId, addedConstraints = listOf(
            constraint,
            secondConstraint
        ))

        commandHandler.handle(command)

        val expectedEventPayloads = listOf(
            SegmentCreatedEvent(segmentName, segmentDescription),
            SegmentGroupingKeyAddedEvent(groupingKeys),
            SegmentAddEntryConstraintEvent(constraint),
            SegmentAddEntryConstraintEvent(secondConstraint),
        )

        assertEquals(expectedEventPayloads, eventStore.getAllPayloads())
    }

    @Test
    fun `given segment exists with existing constraint, when update segment constraints command supplied with duplicate constraint, then throw IllegalArgumentException`() {
        eventStore.append(
            SEGMENT_STREAM, segmentId.toString(), listOf(
                GenericEventEnvelope(SegmentEvents.CREATE_SEGMENT_EVENT.name, version = 1u, SegmentCreatedEvent(segmentName, segmentDescription)),
                GenericEventEnvelope(SegmentEvents.GROUPING_KEY_ADDED_EVENT.name, version = 2u, SegmentGroupingKeyAddedEvent(groupingKeys)),
                GenericEventEnvelope(SegmentEvents.ADD_ENTRY_CONSTRAINT_EVENT.name, version = 3u, SegmentAddEntryConstraintEvent(constraint)),
            )
        )

        val command = AddSegmentEntryConstraintsCommand(segmentId, addedConstraints = listOf(constraint))

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given no events, when add exit segment constraints command supplied, then throw IllegalArgumentException`() {
        val command = AddSegmentExitConstraintsCommand(segmentId, addedConstraints = listOf(constraint))

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given segment exists with no grouping keys, when add segment exit constraints command supplied, then throw IllegalArgumentException`() {
        eventStore.append(
            SEGMENT_STREAM, segmentId.toString(), listOf(
                GenericEventEnvelope(SegmentEvents.CREATE_SEGMENT_EVENT.name, version = 1u, SegmentCreatedEvent(segmentName, segmentDescription)),
            )
        )

        val command = AddSegmentExitConstraintsCommand(segmentId, addedConstraints = listOf(constraint))

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given segment exists with no entry constraints, when add segment exit constraints command supplied, then throw IllegalArgumentException`() {
        eventStore.append(
            SEGMENT_STREAM, segmentId.toString(), listOf(
                GenericEventEnvelope(SegmentEvents.CREATE_SEGMENT_EVENT.name, version = 1u, SegmentCreatedEvent(segmentName, segmentDescription)),
                GenericEventEnvelope(SegmentEvents.GROUPING_KEY_ADDED_EVENT.name, version = 2u, SegmentGroupingKeyAddedEvent(groupingKeys)),
            )
        )

        val command = AddSegmentExitConstraintsCommand(segmentId, addedConstraints = listOf(constraint))

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given segment exists with entry constraints, when add segment exit constraints command supplied, then raise SegmentAddConstraintEvent`() {
        eventStore.append(
            SEGMENT_STREAM, segmentId.toString(), listOf(
                GenericEventEnvelope(SegmentEvents.CREATE_SEGMENT_EVENT.name, version = 1u, SegmentCreatedEvent(segmentName, segmentDescription)),
                GenericEventEnvelope(SegmentEvents.GROUPING_KEY_ADDED_EVENT.name, version = 2u, SegmentGroupingKeyAddedEvent(groupingKeys)),
                GenericEventEnvelope(SegmentEvents.ADD_ENTRY_CONSTRAINT_EVENT.name, version = 3u, SegmentAddEntryConstraintEvent(constraint)),
            )
        )

        val command = AddSegmentExitConstraintsCommand(segmentId, addedConstraints = listOf(constraint))

        commandHandler.handle(command)

        val expectedEventPayloads = listOf(
            SegmentCreatedEvent(segmentName, segmentDescription),
            SegmentGroupingKeyAddedEvent(groupingKeys),
            SegmentAddEntryConstraintEvent(constraint),
            SegmentAddExitConstraintEvent(constraint),
        )

        assertEquals(expectedEventPayloads, eventStore.getAllPayloads())
    }

    @Test
    fun `given segment exists with entry constraints, when add segment exit constraints command supplied with multiple added constraints, then raise multiple SegmentAddConstraintEvent`() {
        eventStore.append(
            SEGMENT_STREAM, segmentId.toString(), listOf(
                GenericEventEnvelope(SegmentEvents.CREATE_SEGMENT_EVENT.name, version = 1u, SegmentCreatedEvent(segmentName, segmentDescription)),
                GenericEventEnvelope(SegmentEvents.GROUPING_KEY_ADDED_EVENT.name, version = 2u, SegmentGroupingKeyAddedEvent(groupingKeys)),
                GenericEventEnvelope(SegmentEvents.ADD_ENTRY_CONSTRAINT_EVENT.name, version = 3u, SegmentAddEntryConstraintEvent(constraint)),
            )
        )

        val secondConstraint = SegmentConstraint("contractId", ContractField("fieldB", ContractFieldType.STRING), SegmentConstraintOperator.EQUAL, "something else")

        val command = AddSegmentExitConstraintsCommand(segmentId, addedConstraints = listOf(
            constraint,
            secondConstraint
        ))

        commandHandler.handle(command)

        val expectedEventPayloads = listOf(
            SegmentCreatedEvent(segmentName, segmentDescription),
            SegmentGroupingKeyAddedEvent(groupingKeys),
            SegmentAddEntryConstraintEvent(constraint),
            SegmentAddExitConstraintEvent(constraint),
            SegmentAddExitConstraintEvent(secondConstraint),
        )

        assertEquals(expectedEventPayloads, eventStore.getAllPayloads())
    }

    @Test
    fun `given segment exists with existing exit constraint, when add segment exit constraints command supplied with duplicate constraint, then throw IllegalArgumentException`() {
        eventStore.append(
            SEGMENT_STREAM, segmentId.toString(), listOf(
                GenericEventEnvelope(SegmentEvents.CREATE_SEGMENT_EVENT.name, version = 1u, SegmentCreatedEvent(segmentName, segmentDescription)),
                GenericEventEnvelope(SegmentEvents.GROUPING_KEY_ADDED_EVENT.name, version = 2u, SegmentGroupingKeyAddedEvent(groupingKeys)),
                GenericEventEnvelope(SegmentEvents.ADD_ENTRY_CONSTRAINT_EVENT.name, version = 3u, SegmentAddEntryConstraintEvent(constraint)),
                GenericEventEnvelope(SegmentEvents.ADD_EXIT_CONSTRAINT_EVENT.name, version = 4u, SegmentAddExitConstraintEvent(constraint)),
            )
        )

        val command = AddSegmentExitConstraintsCommand(segmentId, addedConstraints = listOf(constraint))

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

}

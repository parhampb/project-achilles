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
    private val constraint = SegmentConstraint("constraintId", "contractId", ContractField("fieldA", ContractFieldType.STRING), SegmentConstraintOperator.EQUAL, "something")
    private val constraintRules = ConstraintRule("constraintId", operation = ConstraintRuleOperation.AND)

    @BeforeEach
    fun setup() {
        eventStore = InMemoryEventStore()
        val repository = SegmentRepository(eventStore, timeService)
        commandHandler = SegmentCommandHandler(repository, idGeneratorService, timeService)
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
        val command = AddSegmentConstraintsCommand(segmentId, addedConstraints = listOf(constraint))

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given segment exists with no grouping keys, when update segment constraints command supplied, then throw IllegalArgumentException`() {
        eventStore.append(
            SEGMENT_STREAM, segmentId.toString(), listOf(
                GenericEventEnvelope(SegmentEvents.CREATE_SEGMENT_EVENT.name, version = 1u, SegmentCreatedEvent(segmentName, segmentDescription)),
            )
        )

        val command = AddSegmentConstraintsCommand(segmentId, addedConstraints = listOf(constraint))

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

        val command = AddSegmentConstraintsCommand(segmentId, addedConstraints = listOf(constraint))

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

        val secondConstraint = SegmentConstraint("constraintId2", "contractId", ContractField("fieldB", ContractFieldType.STRING), SegmentConstraintOperator.EQUAL, "something else")

        val command = AddSegmentConstraintsCommand(segmentId, addedConstraints = listOf(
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
                GenericEventEnvelope(SegmentEvents.ADD_CONSTRAINT_EVENT.name, version = 3u, SegmentAddEntryConstraintEvent(constraint)),
            )
        )

        val command = AddSegmentConstraintsCommand(segmentId, addedConstraints = listOf(constraint))

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given no events, when set constraints rule command supplied, then throw IllegalArgumentException`() {
        val command = SetConstraintRulesEngineCommand(segmentId, rules = listOf(constraintRules))

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given segment exists with no grouping keys, when set constraints rule command supplied, then throw IllegalArgumentException`() {
        eventStore.append(
            SEGMENT_STREAM, segmentId.toString(), listOf(
                GenericEventEnvelope(SegmentEvents.CREATE_SEGMENT_EVENT.name, version = 1u, SegmentCreatedEvent(segmentName, segmentDescription)),
            )
        )

        val command = SetConstraintRulesEngineCommand(segmentId, rules = listOf(constraintRules))

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given segment exists with no constraints, when set constraints rule command supplied, then throw IllegalArgumentException`() {
        eventStore.append(
            SEGMENT_STREAM, segmentId.toString(), listOf(
                GenericEventEnvelope(SegmentEvents.CREATE_SEGMENT_EVENT.name, version = 1u, SegmentCreatedEvent(segmentName, segmentDescription)),
                GenericEventEnvelope(SegmentEvents.GROUPING_KEY_ADDED_EVENT.name, version = 2u, SegmentGroupingKeyAddedEvent(groupingKeys)),
            )
        )

        val command = SetConstraintRulesEngineCommand(segmentId, rules = listOf(constraintRules))

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given segment exists with constraints, when set constraints rule command supplied with valid constraint ids, then raise Set Constraints Rule event`() {
        eventStore.append(
            SEGMENT_STREAM, segmentId.toString(), listOf(
                GenericEventEnvelope(SegmentEvents.CREATE_SEGMENT_EVENT.name, version = 1u, SegmentCreatedEvent(segmentName, segmentDescription)),
                GenericEventEnvelope(SegmentEvents.GROUPING_KEY_ADDED_EVENT.name, version = 2u, SegmentGroupingKeyAddedEvent(groupingKeys)),
                GenericEventEnvelope(SegmentEvents.ADD_CONSTRAINT_EVENT.name, version = 3u, SegmentAddEntryConstraintEvent(constraint)),
            )
        )

        val command = SetConstraintRulesEngineCommand(segmentId, rules = listOf(constraintRules))

        commandHandler.handle(command)

        val expectedEventPayloads = listOf(
            SegmentCreatedEvent(segmentName, segmentDescription),
            SegmentGroupingKeyAddedEvent(groupingKeys),
            SegmentAddEntryConstraintEvent(constraint),
            SegmentSetConstraintRulesEngineEvent(listOf(constraintRules))
        )

        assertEquals(expectedEventPayloads, eventStore.getAllPayloads())
    }

    @Test
    fun `given segment exists with constraints, when set constraints rule command supplied with constraint ids not found within segment configuration, then throw IllegalArgumentException`() {
        eventStore.append(
            SEGMENT_STREAM, segmentId.toString(), listOf(
                GenericEventEnvelope(SegmentEvents.CREATE_SEGMENT_EVENT.name, version = 1u, SegmentCreatedEvent(segmentName, segmentDescription)),
                GenericEventEnvelope(SegmentEvents.GROUPING_KEY_ADDED_EVENT.name, version = 2u, SegmentGroupingKeyAddedEvent(groupingKeys)),
                GenericEventEnvelope(SegmentEvents.ADD_CONSTRAINT_EVENT.name, version = 3u, SegmentAddEntryConstraintEvent(constraint)),
            )
        )

        val badConstraintRules = ConstraintRule("badConstraintId", operation = ConstraintRuleOperation.AND)

        val command = SetConstraintRulesEngineCommand(segmentId, rules = listOf(constraintRules, badConstraintRules))

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given segment exists, when reset request command provided, then raise request data reset event`() {
        eventStore.append(
            SEGMENT_STREAM, segmentId.toString(), listOf(
                GenericEventEnvelope(SegmentEvents.CREATE_SEGMENT_EVENT.name, version = 1u, SegmentCreatedEvent(segmentName, segmentDescription)),
            )
        )

        val command = ResetSegmentDataCommand(segmentId)

        commandHandler.handle(command)

        val expectedEventPayloads = listOf(
            SegmentCreatedEvent(segmentName, segmentDescription),
            SegmentResetRequestEvent(timeService.now()),
        )

        assertEquals(expectedEventPayloads, eventStore.getAllPayloads())
    }

    @Test
    fun `given segment does not exist, when reset request command provided, then throw IllegalArgumentException`() {
        val command = ResetSegmentDataCommand(segmentId)

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

}

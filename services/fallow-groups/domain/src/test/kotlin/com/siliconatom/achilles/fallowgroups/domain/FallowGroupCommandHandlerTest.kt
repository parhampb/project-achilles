package com.siliconatom.achilles.fallowgroups.domain

import com.siliconatom.achilles.common.FakeIdGeneratorService
import com.siliconatom.achilles.common.FakeTimeService
import com.siliconatom.achilles.common.serialiser.GroupingKeysSerialiser
import com.siliconatom.achilles.eventstore.api.GenericEventEnvelope
import com.siliconatom.achilles.eventstore.api.InMemoryEventStore
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.*
import kotlin.test.assertEquals

class FallowGroupCommandHandlerTest {

    private lateinit var commandHandler: FallowGroupCommandHandler<Int>
    private lateinit var eventStore: InMemoryEventStore
    private lateinit var randomInclusionDecider: FakeRandomInclusionDecider

    private val fallowGroupId = UUID.randomUUID()
    private val idGeneratorService = FakeIdGeneratorService(fallowGroupId)

    private val now = Instant.now().truncatedTo(ChronoUnit.MICROS)
    private val timeService = FakeTimeService(now)

    @BeforeEach
    fun setup() {
        eventStore = InMemoryEventStore()
        randomInclusionDecider = FakeRandomInclusionDecider()
        val repository = FallowGroupRepository(eventStore, timeService, randomInclusionDecider)
        commandHandler = FallowGroupCommandHandler(repository, idGeneratorService)
    }

    @Test
    fun `given no events, when CreateFallowGroupCommand provided, then create the fallow group and return id`() {
        val segmentId = UUID.randomUUID()
        val command = CreateFallowGroupCommand(
            "name",
            "description",
            segmentId,
        )

        val id = commandHandler.handle(command)

        val actual = eventStore.getAllPayloads()

        val expected = listOf(
            FallowGroupInitialisedEvent("name", "description"),
            SegmentLinkedEvent(segmentId),
        )

        assertEquals(expected, actual)
        assertEquals(fallowGroupId, id)
    }

    @Test
    fun `given events, when CreateFallowGroupCommand provided, then throw IllegalArgumentException`() {
        val segmentId = UUID.randomUUID()
        eventStore.append(FALLOW_GROUP_STREAM, fallowGroupId.toString(), listOf(
            GenericEventEnvelope(
                FallowGroupEvents.FALLOW_GROUP_INITIALISED_EVENT.name,
                version = 1u,
                FallowGroupInitialisedEvent("name", "description"),
            ),
            GenericEventEnvelope(
                FallowGroupEvents.SEGMENT_LINKED_EVENT.name,
                version = 2u,
                SegmentLinkedEvent(segmentId),
            ),
        ))

        val command = CreateFallowGroupCommand(
            "name",
            "description",
            segmentId,
        )

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given no events, when SetInclusionPercentageCommand provided, then throw IllegalArgumentException`() {
        val command = SetInclusionPercentageCommand(
            fallowGroupId,
            percentageInclusion = 10u,
            randomSeed = 10L,
        )

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given events, when SetInclusionPercentageCommand provided, then raise a RandomisedInclusionSetEvent event`() {
        val segmentId = UUID.randomUUID()
        eventStore.append(FALLOW_GROUP_STREAM, fallowGroupId.toString(), listOf(
            GenericEventEnvelope(
                FallowGroupEvents.FALLOW_GROUP_INITIALISED_EVENT.name,
                version = 1u,
                FallowGroupInitialisedEvent("name", "description"),
            ),
            GenericEventEnvelope(
                FallowGroupEvents.SEGMENT_LINKED_EVENT.name,
                version = 2u,
                SegmentLinkedEvent(segmentId),
            ),
        ))

        val command = SetInclusionPercentageCommand(
            fallowGroupId,
            percentageInclusion = 10u,
            randomSeed = 10L,
        )

        commandHandler.handle(command)

        val actual = eventStore.getAllPayloads()

        val expected = listOf(
            FallowGroupInitialisedEvent("name", "description"),
            SegmentLinkedEvent(segmentId),
            RandomisedInclusionSetEvent(percentage = 10u),
        )

        assertEquals(expected, actual)
    }

    @Test
    fun `given randomised percentage set, when SetInclusionPercentageCommand provided, then raise updated RandomisedInclusionSetEvent event`() {
        val segmentId = UUID.randomUUID()
        eventStore.append(FALLOW_GROUP_STREAM, fallowGroupId.toString(), listOf(
            GenericEventEnvelope(
                FallowGroupEvents.FALLOW_GROUP_INITIALISED_EVENT.name,
                version = 1u,
                FallowGroupInitialisedEvent("name", "description"),
            ),
            GenericEventEnvelope(
                FallowGroupEvents.SEGMENT_LINKED_EVENT.name,
                version = 2u,
                SegmentLinkedEvent(segmentId),
            ),
            GenericEventEnvelope(
                FallowGroupEvents.RANDOMISED_INCLUSION_SET_EVENT.name,
                version = 3u,
                RandomisedInclusionSetEvent(percentage = 10u),
            ),
        ))

        val command = SetInclusionPercentageCommand(
            fallowGroupId,
            percentageInclusion = 20u,
            randomSeed = 300L,
        )

        commandHandler.handle(command)

        val actual = eventStore.getAllPayloads()

        val expected = listOf(
            FallowGroupInitialisedEvent("name", "description"),
            SegmentLinkedEvent(segmentId),
            RandomisedInclusionSetEvent(percentage = 10u),
            RandomisedInclusionSetEvent(percentage = 20u),
        )

        assertEquals(expected, actual)
    }

    @Test
    fun `given no events, when AddToFallowGroup command is provided, then throw IllegalArgumentException`() {
        val segmentId = UUID.randomUUID()
        val groupingKeys = listOf(10L)

        val command = AddToFallowGroupCommand(fallowGroupId, segmentId, groupingKeys)

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given fallow group without set inclusion event, when AddToFallowGroup command is provided, then throw IllegalArgumentException`() {
        val segmentId = UUID.randomUUID()
        val groupingKeys = listOf(10L)

        eventStore.append(FALLOW_GROUP_STREAM, fallowGroupId.toString(), listOf(
            GenericEventEnvelope(
                FallowGroupEvents.FALLOW_GROUP_INITIALISED_EVENT.name,
                version = 1u,
                FallowGroupInitialisedEvent("name", "description"),
            ),
            GenericEventEnvelope(
                FallowGroupEvents.SEGMENT_LINKED_EVENT.name,
                version = 2u,
                SegmentLinkedEvent(segmentId),
            ),
        ))

        val command = AddToFallowGroupCommand(fallowGroupId, segmentId, groupingKeys)

        val e = assertThrows<IllegalArgumentException> { commandHandler.handle(command) }
    }

    @Test
    fun `given fallow group, when AddToFallowGroup command is provided with seeded inclusion decide model, then raise SEGMENT_GROUPING_KEY_ENTERED_FALLOW_GROUP_EVENT event`() {
        val segmentId = UUID.randomUUID()
        val groupingKeys = listOf(10L)

        eventStore.append(FALLOW_GROUP_STREAM, fallowGroupId.toString(), listOf(
            GenericEventEnvelope(
                FallowGroupEvents.FALLOW_GROUP_INITIALISED_EVENT.name,
                version = 1u,
                FallowGroupInitialisedEvent("name", "description"),
            ),
            GenericEventEnvelope(
                FallowGroupEvents.SEGMENT_LINKED_EVENT.name,
                version = 2u,
                SegmentLinkedEvent(segmentId),
            ),
            GenericEventEnvelope(
                FallowGroupEvents.RANDOMISED_INCLUSION_SET_EVENT.name,
                version = 3u,
                RandomisedInclusionSetEvent(percentage = 10u),
            ),
        ))

        randomInclusionDecider.addSeededDecideModels(listOf(
            DecideModel(DecideModelOutcome.INCLUDED, percentage = 50u)
        ))
        val command = AddToFallowGroupCommand(fallowGroupId, segmentId, groupingKeys)

        commandHandler.handle(command)

        val actual = eventStore.getAllPayloads()

        val groupingKeysSerialised = GroupingKeysSerialiser.encode(groupingKeys)
        val expected = listOf(
            FallowGroupInitialisedEvent("name", "description"),
            SegmentLinkedEvent(segmentId),
            RandomisedInclusionSetEvent(percentage = 10u),
            SegmentGroupingKeyEnteredFallowGroupEvent(
                segmentId,
                groupingKeysSerialised,
                DecideModel(DecideModelOutcome.INCLUDED, percentage = 50u),
            ),
        )

        assertEquals(expected, actual)
    }

    @Test
    fun `given fallow group, when AddToFallowGroup command is provided with seeded exclusion decide model, then raise SEGMENT_GROUPING_KEY_EXCLUDED_FROM_FALLOW_GROUP_EVENT event`() {
        val segmentId = UUID.randomUUID()
        val groupingKeys = listOf(10L)

        eventStore.append(FALLOW_GROUP_STREAM, fallowGroupId.toString(), listOf(
            GenericEventEnvelope(
                FallowGroupEvents.FALLOW_GROUP_INITIALISED_EVENT.name,
                version = 1u,
                FallowGroupInitialisedEvent("name", "description"),
            ),
            GenericEventEnvelope(
                FallowGroupEvents.SEGMENT_LINKED_EVENT.name,
                version = 2u,
                SegmentLinkedEvent(segmentId),
            ),
            GenericEventEnvelope(
                FallowGroupEvents.RANDOMISED_INCLUSION_SET_EVENT.name,
                version = 3u,
                RandomisedInclusionSetEvent(percentage = 10u),
            ),
        ))

        randomInclusionDecider.addSeededDecideModels(listOf(
            DecideModel(DecideModelOutcome.EXCLUDED, percentage = 5u)
        ))
        val command = AddToFallowGroupCommand(fallowGroupId, segmentId, groupingKeys)

        commandHandler.handle(command)

        val actual = eventStore.getAllPayloads()

        val groupingKeysSerialised = GroupingKeysSerialiser.encode(groupingKeys)
        val expected = listOf(
            FallowGroupInitialisedEvent("name", "description"),
            SegmentLinkedEvent(segmentId),
            RandomisedInclusionSetEvent(percentage = 10u),
            SegmentGroupingKeyExcludedFromFallowGroupEvent(
                segmentId,
                groupingKeysSerialised,
                DecideModel(DecideModelOutcome.EXCLUDED, percentage = 5u),
            ),
        )

        assertEquals(expected, actual)
    }

}

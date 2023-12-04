package com.siliconatom.achilles.fallowgroups.domain

import com.siliconatom.achilles.common.FakeIdGeneratorService
import com.siliconatom.achilles.common.FakeTimeService
import com.siliconatom.achilles.eventstore.api.GenericEventEnvelope
import com.siliconatom.achilles.eventstore.api.InMemoryEventStore
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant
import java.util.*
import kotlin.test.assertEquals

class FallowGroupCommandHandlerTest {

    private lateinit var commandHandler: FallowGroupCommandHandler<Int>
    private lateinit var eventStore: InMemoryEventStore

    private val fallowGroupId = UUID.randomUUID()
    private val idGeneratorService = FakeIdGeneratorService(fallowGroupId)

    private val now = Instant.now()
    private val timeService = FakeTimeService(now)

    @BeforeEach
    fun setup() {
        eventStore = InMemoryEventStore()
        val repository = FallowGroupRepository(eventStore, timeService)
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
            RandomisedInclusionSetEvent(percentage = 10u, seed = 10L),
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
                RandomisedInclusionSetEvent(percentage = 10u, seed = 10L),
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
            RandomisedInclusionSetEvent(percentage = 10u, seed = 10L),
            RandomisedInclusionSetEvent(percentage = 20u, seed = 300L),
        )

        assertEquals(expected, actual)
    }

}

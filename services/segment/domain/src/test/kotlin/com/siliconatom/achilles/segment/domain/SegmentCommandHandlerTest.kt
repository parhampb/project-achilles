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
    private val groupingKeys = listOf(SegmentGroupingKey("contractId", ContractField("fieldA", ContractFieldType.STRING)))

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

}

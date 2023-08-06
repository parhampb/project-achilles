package com.siliconatom.achilles.eventstore.api

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class AggregateRootTest {

    @ParameterizedTest
    @ValueSource(strings = ["", " ", "\t", "\n"])
    fun `given blank aggregate id, when constructing, then throw exception`(id: String) {
        val exception = assertThrows<IllegalArgumentException> { AggregateRoot(id) }
        assertEquals("aggregate root id must be a non blank string", exception.message)
    }

    @Nested
    inner class GivenValidId {
        private val validId = "id"

        private val eventType1 = "test"
        private val version1 = 1u
        private val eventPayload1 = "Test"
        private val eventEnvelope = GenericEventEnvelope(eventType1, version1, eventPayload1)
        private lateinit var aggregate: DummyAggregate

        @BeforeEach
        fun setup() {
            aggregate = DummyAggregate(validId)
            aggregate.registerEventHandler<String>(eventType1) {}
        }

        @Test
        fun `when checking constructorId, then id matches`() {
            assertEquals(validId, aggregate.id)
        }

        @Test
        fun `given an event envelope, when added event, then unpublished events contains 1 event`() {
            aggregate.addEvent(eventEnvelope)

            val events = aggregate.getUnpublishedEvents()
            assertEquals(1, events.size)
            assertEquals(eventType1, events[0].getType())
            assertEquals("Test", events[0].getPayload())
            assertEquals(mapOf<String, String>(), events[0].getMetadata())
        }

        @Test
        fun `given an event type and payload, when added event, then unpublished events contains 1 event`() {
            aggregate.addEvent(eventType1, "Test")

            val events = aggregate.getUnpublishedEvents()
            assertEquals(1, events.size)
            assertEquals(eventType1, events[0].getType())
            assertEquals("Test", events[0].getPayload())
            assertEquals(mapOf<String, String>(), events[0].getMetadata())
        }

        @Test
        fun `given an event type and payload and metadata, when added event, then unpublished events contains 1 event`() {
            aggregate.addEvent(eventType1, "Test", mutableMapOf("name" to "me"))

            val events = aggregate.getUnpublishedEvents()
            assertEquals(1, events.size)
            assertEquals(eventType1, events[0].getType())
            assertEquals("Test", events[0].getPayload())
            assertEquals(mapOf("name" to "me"), events[0].getMetadata())
        }

        @Test
        fun `given a single registered handler, when added event, then handler is called`() {
            aggregate.registerEventHandler<String>(eventType1) { assertEquals("Test", it) }
            aggregate.addEvent(eventEnvelope)
        }

        @Test
        fun `given two registered handler, when added event, then correct handler is called`() {
            aggregate.registerEventHandler<String>(eventType1) { assertEquals("Test", it) }
            aggregate.registerEventHandler<Any>("shouldNotBeCalled") { assertTrue(false) }
            aggregate.addEvent(eventEnvelope)
        }

        @Test
        fun `given unpublishedEvent, when commit, then clear unpublishedEvents and bump committedVersion`() {
            aggregate.registerEventHandler<String>(eventType1) {  }
            aggregate.addEvent(eventType1, "payload")

            assertEquals(1, aggregate.getUnpublishedEvents().size)

            aggregate.commit()

            assertEquals(0, aggregate.getUnpublishedEvents().size)
            assertEquals(1u, aggregate.committedVersionNumber)
        }
    }

}

private class DummyAggregate(id: String) : AggregateRoot(id) {
    fun addEvent(event: GenericEventEnvelope) = add(event)
    fun addEvent(eventType: String, payload: Any) = add(eventType, payload)
    fun addEvent(eventType: String, payload: Any, metadata: MutableMap<String, Any>) = add(eventType, payload, metadata)
    fun <T> registerEventHandler(eventType: String, consumer: (event: T) -> Unit) = registerHandler(eventType, consumer)
}

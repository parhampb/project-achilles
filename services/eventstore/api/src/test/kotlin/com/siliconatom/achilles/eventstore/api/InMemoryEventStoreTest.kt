package com.siliconatom.achilles.eventstore.api

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Duration
import kotlin.concurrent.thread

class InMemoryEventStoreTest {

    private val streamType1 = "streamType1"
    private val streamType2 = "streamType2"
    private val streamId1 = "streamType1"
    private val streamId2 = "streamType2"
    private val eventType = "eventType"
    private val payload = "payload"
    private val version1 = 1u
    private val version2 = 2u

    private lateinit var eventStore: InMemoryEventStore

    @BeforeEach
    fun setup() {
        eventStore = InMemoryEventStore()
    }

    @Test
    fun `given no events, when append new envelope to store, then store envelope at position 1`() {
        val envelope = GenericEventEnvelope(
            eventType,
            version1,
            payload,
        )

        eventStore.append(streamType1, streamId1, listOf(envelope))

        val expectedList = listOf(
            StreamEnclosedEnvelope(
                streamType1,
                streamId1,
                PersistedEventEnvelope(
                    InMemoryBookmark(1),
                    eventType,
                    version1,
                    payload,
                    hashMapOf(),
                ),
            ),
        )
        assertEquals(expectedList, eventStore.getAllEvents())
    }

    @Test
    fun `given an event at position 1, then append new envelope to store, then store envelope at position 2`() {
        val envelopeStart = GenericEventEnvelope(eventType = "test", version1, payload = "some payload", hashMapOf())
        eventStore.append(streamType1, streamId1, listOf(envelopeStart))
        val persistedEnvelopeStart = StreamEnclosedEnvelope(
            streamType1,
            streamId1,
            PersistedEventEnvelope(InMemoryBookmark(1), envelopeStart.getType(), envelopeStart.getVersion(), envelopeStart.getPayload(), envelopeStart.getMetadata()),
        )

        val envelope = GenericEventEnvelope(
            eventType,
            version2,
            payload,
        )
        eventStore.append(streamType1, streamId1, listOf(envelope))

        val expectedList = listOf(
            persistedEnvelopeStart,
            StreamEnclosedEnvelope(
                streamType1,
                streamId1,
                PersistedEventEnvelope(
                    InMemoryBookmark(2),
                    eventType,
                    version2,
                    payload,
                    hashMapOf(),
                ),
            ),
        )
        assertEquals(expectedList, eventStore.getAllEvents())
    }

    @Test
    fun `given no events, when reading from stream, then return no events`() {
        val events = eventStore.readStream(streamType1, streamId1)
        assertEquals(emptyList<Any>(), events)
    }

    @Test
    fun `given events only in a single stream, when reading from stream, then return all events`() {
        val envelopeStart = GenericEventEnvelope(eventType = "test", version1, payload = "some payload", hashMapOf())
        eventStore.append(streamType1, streamId1, listOf(envelopeStart))

        val expectedEvents = listOf(
            PersistedEventEnvelope(InMemoryBookmark(1), envelopeStart.getType(), envelopeStart.getVersion(), envelopeStart.getPayload(), envelopeStart.getMetadata()),
        )
        val events = eventStore.readStream(streamType1, streamId1)
        assertEquals(expectedEvents, events)
    }

    @Test
    fun `given events from 2 streams, when reading from stream1, then return only events related to stream1`() {
        val envelopeStart1 = GenericEventEnvelope(eventType = "test", version1, payload = "some payload", hashMapOf())
        eventStore.append(streamType1, streamId1, listOf(envelopeStart1))
        val envelopeStart2 = GenericEventEnvelope(eventType = "test2", version1, payload = "some payload2", hashMapOf())
        eventStore.append(streamType1, streamId2, listOf(envelopeStart2))

        val expectedEvents = listOf(
            PersistedEventEnvelope(InMemoryBookmark(1), envelopeStart1.getType(), envelopeStart1.getVersion(), envelopeStart1.getPayload(), envelopeStart1.getMetadata()),
        )
        val events = eventStore.readStream(streamType1, streamId1)
        assertEquals(expectedEvents, events)
    }

    @Test
    fun `given events in stream id with different stream type, when reading from same stream id but another stream type, then return no events`() {
        val envelopeStart = GenericEventEnvelope(eventType = "test", version1, payload = "some payload", hashMapOf())
        eventStore.append(streamType1, streamId1, listOf(envelopeStart))

        val events = eventStore.readStream(streamType2, streamId1)
        assertEquals(emptyList<Any>(), events)
    }

    @Test
    fun `given no events, when reading from bookmark 0, then return empty list`() {
        val events = eventStore.fromBookmark(InMemoryBookmark(0))
        assertEquals(emptyList<Any>(), events)
    }

    @Test
    fun `given 5 events, when reading from bookmark 3, then return events 4 and 5 only`() {
        repeat(5) {
            val envelope = GenericEventEnvelope(eventType = "eventType${it}", version = it.toUInt() + 1u, payload = "index $it")
            eventStore.append(streamType1, streamId1, listOf(envelope))
        }

        val expectedEvents = listOf(
            StreamEnclosedEnvelope(streamType1, streamId1, PersistedEventEnvelope(InMemoryBookmark(4), "eventType3", version = 4u, "index 3", hashMapOf())),
            StreamEnclosedEnvelope(streamType1, streamId1, PersistedEventEnvelope(InMemoryBookmark(5), "eventType4", version = 5u, "index 4", hashMapOf())),
        )
        val events = eventStore.fromBookmark(InMemoryBookmark(3))

        assertEquals(expectedEvents, events)
    }

    @Test
    fun `given 5 events, when reading from bookmark 5, then return empty list`() {
        repeat(5) {
            val envelope = GenericEventEnvelope(eventType = "eventType${it}", version = it.toUInt() + 1u, payload = "index $it")
            eventStore.append(streamType1, streamId1, listOf(envelope))
        }

        val events = eventStore.fromBookmark(InMemoryBookmark(5))
        assertEquals(emptyList<Any>(), events)
    }

    @Test
    fun `given no events, when loading stream metadata, then return default metadata`() {
        val metadata = eventStore.readStreamMetadata(streamType1, streamId1)
        assertEquals(StreamMetadata(streamType1, streamId1, version = 0u, lastEventType = STREAM_METADATA_NO_LAST_EVENT_TYPE), metadata)
    }

    @Test
    fun `given events, when loading stream metadata, then return correct metadata`() {
        val envelopeStart = GenericEventEnvelope(eventType = "test", version1, payload = "some payload", hashMapOf())
        eventStore.append(streamType1, streamId1, listOf(envelopeStart))

        val metadata = eventStore.readStreamMetadata(streamType1, streamId1)
        assertEquals(StreamMetadata(streamType1, streamId1, version1, lastEventType = "test"), metadata)
    }

    @Test
    fun `given events, when new events added and stream metadata loaded, then return updated metadata`() {
        val envelopeStart = GenericEventEnvelope(eventType = "test", version1, payload = "some payload", hashMapOf())
        eventStore.append(streamType1, streamId1, listOf(envelopeStart))

        val metadataTest = eventStore.readStreamMetadata(streamType1, streamId1)
        assertEquals(StreamMetadata(streamType1, streamId1, version1, lastEventType = "test"), metadataTest)

        val envelopeUpdate = GenericEventEnvelope(eventType = "test2", version2, payload = "some payload", hashMapOf())
        eventStore.append(streamType1, streamId1, listOf(envelopeUpdate))

        val metadata = eventStore.readStreamMetadata(streamType1, streamId1)
        assertEquals(StreamMetadata(streamType1, streamId1, version2, lastEventType = "test2"), metadata)
    }

    @Test
    fun `given no events, when streamFrom, then return nothing`() {
        val eventsRead = mutableListOf<StreamEnclosedEnvelope<Int>>()

        thread(start = true) {
            val delayFunction: (retryCount: Int) -> Duration = {
                if (it < 2) {
                    Duration.ofMillis(250)
                } else {
                    throw RuntimeException()
                }
            }

            try {
                eventStore.streamFrom(InMemoryBookmark(position = 0), delayFunction).forEach {
                    eventsRead.add(it)
                }
            } catch (e: RuntimeException) {
                // this is assumed, mainly to stop redundant logging of thread crash
            }
        }.join()

        assertTrue(eventsRead.isEmpty())
    }

    @Test
    fun `given no events, when streamFrom and new events added, then return new events`() {
        val envelopeStart = GenericEventEnvelope(eventType = "test", version1, payload = "some payload", hashMapOf())
        val eventsRead = mutableListOf<StreamEnclosedEnvelope<Int>>()

        thread(start = true) {
            var eventAdded = false
            val delayFunction: (retryCount: Int) -> Duration = {
                if (it == 2 && !eventAdded) {
                    eventStore.append(streamType1, streamId1, listOf(envelopeStart))
                    eventAdded = true
                    Duration.ofMillis(100)
                } else if (it < 4) {
                    Duration.ofMillis(100)
                } else {
                    throw RuntimeException()
                }
            }

            try {
                eventStore.streamFrom(InMemoryBookmark(position = 0), delayFunction).forEach {
                    eventsRead.add(it)
                }
            } catch (e: RuntimeException) {
                // this is assumed, mainly to stop redundant logging of thread crash
            }
        }.join()

        val expectedEvents = listOf(
            StreamEnclosedEnvelope(streamType1, streamId1, PersistedEventEnvelope(InMemoryBookmark(1), "test", version = 1u, "some payload", hashMapOf())),
        )

        assertEquals(expectedEvents, eventsRead)
    }

    @Test
    fun `given events, when streamFrom at the start, then return existing events`() {
        val envelopeStart = GenericEventEnvelope(eventType = "test1", version1, payload = "some payload 1", hashMapOf())
        eventStore.append(streamType2, streamId2, listOf(envelopeStart))

        val envelopeStart2 = GenericEventEnvelope(eventType = "test2", version2, payload = "some payload 2", hashMapOf())

        val eventsRead = mutableListOf<StreamEnclosedEnvelope<Int>>()

        thread(start = true) {
            var eventAdded = false
            val delayFunction: (retryCount: Int) -> Duration = {
                if (it == 2 && !eventAdded) {
                    eventStore.append(streamType1, streamId1, listOf(envelopeStart2))
                    eventAdded = true
                    Duration.ofMillis(100)
                } else if (it < 4) {
                    Duration.ofMillis(100)
                } else {
                    throw RuntimeException()
                }
            }

            try {
                eventStore.streamFrom(InMemoryBookmark(position = 0), delayFunction).forEach {
                    eventsRead.add(it)
                }
            } catch (e: RuntimeException) {
                // this is assumed, mainly to stop redundant logging of thread crash
            }
        }.join()

        val expectedEvents = listOf(
            StreamEnclosedEnvelope(streamType2, streamId2, PersistedEventEnvelope(InMemoryBookmark(1), "test1", version = 1u, "some payload 1", hashMapOf())),
            StreamEnclosedEnvelope(streamType1, streamId1, PersistedEventEnvelope(InMemoryBookmark(2), "test2", version = 2u, "some payload 2", hashMapOf())),
        )

        assertEquals(expectedEvents, eventsRead)
    }

}

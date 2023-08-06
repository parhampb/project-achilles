package com.siliconatom.achilles.eventstore.postgres

import com.siliconatom.achilles.eventstore.api.DuplicateVersionException
import com.siliconatom.achilles.eventstore.api.GenericEventEnvelope
import com.siliconatom.achilles.eventstore.api.PersistedEventEnvelope
import com.siliconatom.achilles.eventstore.api.STREAM_METADATA_NO_LAST_EVENT_TYPE
import com.siliconatom.achilles.eventstore.api.StreamEnclosedEnvelope
import com.siliconatom.achilles.eventstore.api.StreamMetadata
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class PostgresEventStoreTest {

    private lateinit var eventStore: PostgresEventStore

    private val eventStoreTable = "${TestDataSource.EVENTSTORE_SCHEMA}.events"
    private val streamType = "streamType"
    private val streamId = "streamId"
    private val envelope = GenericEventEnvelope(
        eventType = DummyEventType.BASIC.name,
        version = 1u,
        payload = BasicEvent("payload"),
        eventMetadata = mutableMapOf(
            "some_key" to "some_value",
        ),
    )

    @BeforeEach
    fun setup() {
        val dataSource = TestDataSource.prepare()
        val serialiser = TestSerialiser()
        eventStore = PostgresEventStore(dataSource, serialiser, serialiser)
    }

    @Test
    fun `given no pending events, when append to event store, then no events saved`() {
        eventStore.append(streamType, streamId, listOf())

        val query = """
            SELECT *
            FROM $eventStoreTable
            WHERE stream_type = '$streamType' and stream_id = '$streamId'
        """.trimIndent()

        TestDataSource.executeQuery(query).use { rs ->
            assertFalse(rs.next())
        }
    }

    @Test
    fun `given no events, when append pending events to event store, then events saved`() {
        eventStore.append(streamType, streamId, listOf(envelope))

        val query = """
            SELECT tx_id, stream_type, stream_id, event_type, version, payload, metadata
            FROM $eventStoreTable
            WHERE stream_type = '$streamType' AND stream_id = '$streamId'
        """.trimIndent()

        TestDataSource.executeQuery(query).use { rs ->
            rs.next()

            assertEquals(streamType, rs.getString("stream_type"))
            assertEquals(streamId, rs.getString("stream_id"))
            assertEquals(DummyEventType.BASIC.name, rs.getString("event_type"))
            assertEquals(1, rs.getInt("version"))
            assertEquals("""{"payloadStr":"payload"}""", rs.getString("payload"))
            assertEquals("""{"some_key":"some_value"}""", rs.getString("metadata"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given no events, when multiple events with same version appended to event store, then throw exception`() {
        val e = assertThrows<DuplicateVersionException> { eventStore.append(streamType, streamId, listOf(envelope, envelope)) }
        assertEquals("duplicate version[${envelope.getVersion()}, ${envelope.getVersion()}] in streamType[$streamType] and streamId[$streamId]", e.message)
    }

    @Test
    fun `given events, when multiple events with same version appended to event store, but pending list has an extra item, then save none of the pending items`() {
        eventStore.append(streamType, streamId, listOf(envelope))

        val newEnvelope = envelope.copy(version = 2u)
        assertThrows<DuplicateVersionException> { eventStore.append(streamType, streamId, listOf(envelope, newEnvelope)) }

        val query = """
            SELECT COUNT(*)
            FROM $eventStoreTable
            WHERE stream_type = '$streamType' AND stream_id = '$streamId'
        """.trimIndent()

        TestDataSource.executeQuery(query).use { rs ->
            rs.next()
            assertEquals(1, rs.getInt(1))
        }
    }

    @Test
    fun `given no events, when reading stream, then return an empty list`() {
        val events = eventStore.readStream(streamType, streamId)
        assertEquals(0, events.toList().size)
    }

    @Test
    fun `given events, when reading another streamId with no events, then return an empty list`() {
        eventStore.append(streamType, streamId, listOf(envelope))

        val newStreamId = "another_stream_id"
        val events = eventStore.readStream(streamType, newStreamId)
        assertEquals(0, events.toList().size)
    }

    @Test
    fun `given events, when reading another streamType with no events, then return an empty list`() {
        eventStore.append(streamType, streamId, listOf(envelope))

        val newStreamType = "another_stream_type"
        val events = eventStore.readStream(newStreamType, streamId)
        assertEquals(0, events.toList().size)
    }

    @Test
    fun `given events, when reading streamType and streamId, then return correct envelope`() {
        eventStore.append(streamType, streamId, listOf(envelope))

        val events = eventStore.readStream(streamType, streamId).toList()

        assertEquals(1, events.size)
        assertEquals(
            PersistedEventEnvelope(
                PostgresBookmark(events[0].getBookmark().get().txId, envelope.getVersion().toInt()),
                envelope.getType(),
                envelope.getVersion(),
                envelope.getPayload(),
                envelope.getMetadata(),
            ),
            events[0],
        )
    }

    @Test
    fun `given no events, when reading from bookmark of tx_id 0 and version 0, then return empty list`() {
        val events = eventStore.fromBookmark(PostgresBookmark(0, 0))
        assertEquals(emptyList<Any>(), events)
    }

    @Test
    fun `given events with tx_id of x and x - 1, when reading from bookmark of tx_id of x - 1, then return only events with tx_id x`() {
        eventStore.append(streamType, streamId, listOf(
            envelope.copy(version = 1u),
            envelope.copy(version = 2u),
            envelope.copy(version = 3u),
            envelope.copy(version = 4u),
        ))

        val baseTxId = TestDataSource.getCurrentMaxTxId()

        eventStore.append(streamType, streamId, listOf(
            envelope.copy(version = 5u),
            envelope.copy(version = 6u),
            envelope.copy(version = 7u),
            envelope.copy(version = 8u),
        ))

        val nextTxId = baseTxId + 1

        val expectedEvents = listOf(
            StreamEnclosedEnvelope(streamType, streamId, PersistedEventEnvelope(PostgresBookmark(nextTxId, 5), envelope.getType(), 5u, envelope.getPayload(), envelope.getMetadata())),
            StreamEnclosedEnvelope(streamType, streamId, PersistedEventEnvelope(PostgresBookmark(nextTxId, 6), envelope.getType(), 6u, envelope.getPayload(), envelope.getMetadata())),
            StreamEnclosedEnvelope(streamType, streamId, PersistedEventEnvelope(PostgresBookmark(nextTxId, 7), envelope.getType(), 7u, envelope.getPayload(), envelope.getMetadata())),
            StreamEnclosedEnvelope(streamType, streamId, PersistedEventEnvelope(PostgresBookmark(nextTxId, 8), envelope.getType(), 8u, envelope.getPayload(), envelope.getMetadata())),
        )
        val events = eventStore.fromBookmark(PostgresBookmark(baseTxId, 0))

        assertEquals(expectedEvents, events)
    }

    @Test
    fun `given events with tx_id of x and version, when reading from bookmark of tx_id x and version 2, then return only events with tx_id x + 1 and x with version 3 onwards`() {
        eventStore.append(streamType, streamId, listOf(
            envelope.copy(version = 1u),
            envelope.copy(version = 2u),
            envelope.copy(version = 3u),
            envelope.copy(version = 4u),
        ))

        val baseTxId = TestDataSource.getCurrentMaxTxId()

        eventStore.append(streamType, streamId, listOf(
            envelope.copy(version = 5u),
            envelope.copy(version = 6u),
            envelope.copy(version = 7u),
            envelope.copy(version = 8u),
        ))

        val nextTxId = baseTxId + 1

        val expectedEvents = listOf(
            StreamEnclosedEnvelope(streamType, streamId, PersistedEventEnvelope(PostgresBookmark(nextTxId, 7), envelope.getType(), 7u, envelope.getPayload(), envelope.getMetadata())),
            StreamEnclosedEnvelope(streamType, streamId, PersistedEventEnvelope(PostgresBookmark(nextTxId, 8), envelope.getType(), 8u, envelope.getPayload(), envelope.getMetadata())),
        )
        val events = eventStore.fromBookmark(PostgresBookmark(nextTxId, 6))

        assertEquals(expectedEvents, events)
    }

    @Test
    fun `given 1500 events, when reading from bookmark tx_id 0, then only return the first 1000 events`() {
        repeat(15) { i ->
            val events = mutableListOf<GenericEventEnvelope>()
            repeat(100) { j ->
                val newVersion = ((i * 100) + j + 1).toUInt()
                events.add(envelope.copy(version = newVersion))
            }
            eventStore.append(streamType, streamId, events)
        }

        val events = eventStore.fromBookmark(PostgresBookmark(0, 0))
        assertEquals(1000, events.toList().size)
    }

    @Test
    fun `given no events, when loading stream metadata, then return default metadata`() {
        val metadata = eventStore.readStreamMetadata(streamType, streamId)
        assertEquals(StreamMetadata(streamType, streamId, version = 0u, lastEventType = STREAM_METADATA_NO_LAST_EVENT_TYPE), metadata)
    }

    @Test
    fun `given events, when loading stream metadata, then return correct metadata`() {
        val envelopeStart = GenericEventEnvelope(DummyEventType.BASIC.name, version = 1u, BasicEvent("some payload"), hashMapOf())
        eventStore.append(streamType, streamId, listOf(envelopeStart))

        val metadata = eventStore.readStreamMetadata(streamType, streamId)
        assertEquals(StreamMetadata(streamType, streamId, version = 1u, lastEventType = DummyEventType.BASIC.name), metadata)
    }

    @Test
    fun `given events, when new events added and stream metadata loaded, then return updated metadata`() {
        val envelopeStart = GenericEventEnvelope(DummyEventType.BASIC.name, version = 1u, BasicEvent("some payload"), hashMapOf())
        eventStore.append(streamType, streamId, listOf(envelopeStart))

        val metadataTest = eventStore.readStreamMetadata(streamType, streamId)
        assertEquals(StreamMetadata(streamType, streamId, version = 1u, lastEventType = DummyEventType.BASIC.name), metadataTest)

        val envelopeUpdate = GenericEventEnvelope(DummyEventType.BASIC2.name, version = 2u, BasicEvent("some payload"), hashMapOf())
        eventStore.append(streamType, streamId, listOf(envelopeUpdate))

        val metadata = eventStore.readStreamMetadata(streamType, streamId)
        assertEquals(StreamMetadata(streamType, streamId, version = 2u, lastEventType = DummyEventType.BASIC2.name), metadata)
    }

    @Nested
    inner class DifferentTableName {

        private val alternativeTableName = "${TestDataSource.ALT_EVENTSTORE_SCHEMA}.alt_events"

        @BeforeEach
        fun setup() {
            val dataSource = TestDataSource.prepare()
            val serialiser = TestSerialiser()
            eventStore = PostgresEventStore(dataSource, serialiser, serialiser, alternativeTableName)
        }

        @Test
        fun `given no events, when append pending events to event store, then events saved`() {
            eventStore.append(streamType, streamId, listOf(envelope))

            val query = """
            SELECT tx_id, stream_type, stream_id, event_type, version, payload, metadata
            FROM $alternativeTableName
            WHERE stream_type = '$streamType' and stream_id = '$streamId'
        """.trimIndent()

            TestDataSource.executeQuery(query).use { rs ->
                rs.next()

                assertEquals(streamType, rs.getString("stream_type"))
                assertEquals(streamId, rs.getString("stream_id"))
                assertEquals(DummyEventType.BASIC.name, rs.getString("event_type"))
                assertEquals(1, rs.getInt("version"))
                assertEquals("""{"payloadStr":"payload"}""", rs.getString("payload"))
                assertEquals("""{"some_key":"some_value"}""", rs.getString("metadata"))

                assertFalse(rs.next())
            }
        }

        @Test
        fun `given events, when reading streamType and streamId, then return correct envelope`() {
            eventStore.append(streamType, streamId, listOf(envelope))

            val events = eventStore.readStream(streamType, streamId).toList()

            assertEquals(1, events.size)
            assertEquals(
                PersistedEventEnvelope(
                    PostgresBookmark(events[0].getBookmark().get().txId, envelope.getVersion().toInt()),
                    envelope.getType(),
                    envelope.getVersion(),
                    envelope.getPayload(),
                    envelope.getMetadata(),
                ),
                events[0],
            )
        }

        @Test
        fun `given events, when reading from bookmark tx_id 0, then return events`() {
            eventStore.append(streamType, streamId, listOf(envelope))

            val events = eventStore.fromBookmark(PostgresBookmark(0, 0)).toList()

            assertEquals(1, events.size)
        }
    }

}

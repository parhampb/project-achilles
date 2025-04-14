package com.siliconatom.achilles.eventstore.postgres

import com.kortexium.common.database.SqlSource
import com.kortexium.common.database.TestDataSource
import com.siliconatom.achilles.eventstore.api.*
import org.junit.jupiter.api.*
import org.junit.jupiter.api.Assertions.*
import java.sql.SQLException
import java.time.Duration
import kotlin.concurrent.thread

class PostgresEventStoreTest {

    private val dataSourceUtil = TestDataSource(listOf(
        SqlSource("event_store", "/database-eventstore-postgres"),
        SqlSource("alternative_schema", "/test-database-eventstore-postgres"),
    ))

    private lateinit var eventStore: PostgresEventStore

    private val eventStoreTable = "event_store.events"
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
    val serialiser = TestSerialiser()

    @BeforeEach
    fun setup() {
        dataSourceUtil.reset()
        eventStore = PostgresEventStore(TestDataSource.Companion.dataSource, serialiser, serialiser)
    }

    @Test
    fun `given no pending events, when append to event store, then no events saved`() {
        eventStore.append(streamType, streamId, listOf())

        val query = """
            SELECT *
            FROM $eventStoreTable
            WHERE stream_type = '$streamType' and stream_id = '$streamId'
        """.trimIndent()

        dataSourceUtil.executeQuery(query).use { rs ->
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

        dataSourceUtil.executeQuery(query).use { rs ->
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

        dataSourceUtil.executeQuery(query).use { rs ->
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
                PostgresBookmark((events[0].getBookmark() as PostgresBookmark).txId, envelope.getVersion().toInt()),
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

        val baseTxId = dataSourceUtil.getCurrentMaxTxId()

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

        val baseTxId = dataSourceUtil.getCurrentMaxTxId()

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

    @Test
    fun `given no events, when streamFrom, then return nothing`() {
        val eventsRead = mutableListOf<StreamEnclosedEnvelope>()

        thread(start = true) {
            val delayFunction: (retryCount: Int) -> Duration = {
                if (it < 2) {
                    Duration.ofMillis(250)
                } else {
                    throw RuntimeException()
                }
            }

            try {
                eventStore.streamFrom(PostgresBookmark(txId = 0, version = 0), delayFunction).forEach {
                    eventsRead.add(it)
                }
            } catch (e: SQLException) {
                assertTrue(false)
            } catch (e: RuntimeException) {
                // this is assumed, mainly to stop redundant logging of thread crash
            }
        }.join()

        assertTrue(eventsRead.isEmpty())
    }

    @Test
    fun `given no events, when streamFrom and new events added, then return new events`() {
        val envelopeStart = GenericEventEnvelope(DummyEventType.BASIC.name, version = 1u, BasicEvent("some payload"), hashMapOf())
        val eventsRead = mutableListOf<StreamEnclosedEnvelope>()

        thread(start = true) {
            var eventAdded = false
            val delayFunction: (retryCount: Int) -> Duration = {
                if (it == 2 && !eventAdded) {
                    eventStore.append(streamType, streamId, listOf(envelopeStart))
                    eventAdded = true
                    Duration.ofMillis(100)
                } else if (it < 4) {
                    Duration.ofMillis(100)
                } else {
                    throw RuntimeException()
                }
            }

            try {
                eventStore.streamFrom(PostgresBookmark(txId = 0, version = 0), delayFunction).forEach {
                    eventsRead.add(it)
                }
            } catch (e: SQLException) {
                assertTrue(false)
            } catch (e: RuntimeException) {
                // this is assumed, mainly to stop redundant logging of thread crash
            }
        }.join()

        val expectedEvents = listOf(
            BasicEvent("some payload"),
        )

        assertEquals(expectedEvents, eventsRead.map { it.bookmarkedEventEnvelope.getPayload() as BasicEvent })
    }

    @Test
    fun `given events, when streamFrom at the start, then return existing events`() {
        val envelopeStart = GenericEventEnvelope(DummyEventType.BASIC.name, version = 1u, BasicEvent("some payload 1"), hashMapOf())
        eventStore.append("streamType2", "streamId2", listOf(envelopeStart))

        val envelopeStart2 = GenericEventEnvelope(DummyEventType.BASIC.name, version = 2u, BasicEvent("some payload 2"), hashMapOf())

        val eventsRead = mutableListOf<StreamEnclosedEnvelope>()

        thread(start = true) {
            var eventAdded = false
            val delayFunction: (retryCount: Int) -> Duration = {
                if (it == 2 && !eventAdded) {
                    eventStore.append(streamType, streamId, listOf(envelopeStart2))
                    eventAdded = true
                    Duration.ofMillis(100)
                } else if (it < 4) {
                    Duration.ofMillis(100)
                } else {
                    throw RuntimeException()
                }
            }

            try {
                eventStore.streamFrom(PostgresBookmark(txId = 0, version = 0), delayFunction).forEach {
                    eventsRead.add(it)
                }
            } catch (e: SQLException) {
                assertTrue(false)
            } catch (e: RuntimeException) {
                // this is assumed, mainly to stop redundant logging of thread crash
            }
        }.join()

        val expectedEvents = listOf(
            BasicEvent("some payload 1"),
            BasicEvent("some payload 2"),
        )

        assertEquals(expectedEvents, eventsRead.map { it.bookmarkedEventEnvelope.getPayload() as BasicEvent })
    }

    @Test
    fun `given no events, when batchReadStream, then return no results`() {
        val events = eventStore.batchReadStream(streamType, PostgresBookmark(txId = 0, version = 0), limit = 1000u)

        assertTrue(events.isEmpty())
    }

    @Test
    fun `given events with streamType, when batchReadStream, then return items`() {
        val nextTxId = dataSourceUtil.getCurrentMaxTxId() + 1
        eventStore.append(streamType, streamId, listOf(envelope))

        val events = eventStore.batchReadStream(streamType, PostgresBookmark(txId = 0, version = 0), limit = 1000u)

        val expectedData = listOf(
            StreamEnclosedEnvelope(
                streamType,
                streamId,
                PersistedEventEnvelope(
                    PostgresBookmark(txId = nextTxId, version = 1),
                    envelope.getType(),
                    envelope.getVersion(),
                    envelope.getPayload(),
                    envelope.getMetadata(),
                ),
            ),
        )

        assertEquals(expectedData, events)
    }

    @Test
    fun `given 2 events with streamType, when batchReadStream with limit of 1, then return first item`() {
        val nextTxId = dataSourceUtil.getCurrentMaxTxId() + 1
        eventStore.append(streamType, streamId, listOf(envelope, envelope.copy(version = 2u)))

        val events = eventStore.batchReadStream(streamType, PostgresBookmark(txId = 0, version = 0), limit = 1000u)

        val expectedData = listOf(
            StreamEnclosedEnvelope(
                streamType,
                streamId,
                PersistedEventEnvelope(
                    PostgresBookmark(txId = nextTxId, version = 1),
                    envelope.getType(),
                    envelope.getVersion(),
                    envelope.getPayload(),
                    envelope.getMetadata(),
                )
            ),
            StreamEnclosedEnvelope(
                streamType,
                streamId,
                PersistedEventEnvelope(
                    PostgresBookmark(txId = nextTxId, version = 2),
                    envelope.getType(),
                    version = 2u,
                    envelope.getPayload(),
                    envelope.getMetadata(),
                ),
            ),
        )

        assertEquals(expectedData, events)
    }

    @Test
    fun `given 2 events with streamType, when batchReadStream with limit of 1 and bookmark of 1, then return second item`() {
        val nextTxId = dataSourceUtil.getCurrentMaxTxId() + 1
        eventStore.append(streamType, streamId, listOf(envelope, envelope.copy(version = 2u)))

        val events = eventStore.batchReadStream(streamType, PostgresBookmark(txId = 0, version = 0), limit = 1u)

        val expectedData = listOf(
            StreamEnclosedEnvelope(
                streamType,
                streamId,
                PersistedEventEnvelope(
                    PostgresBookmark(txId = nextTxId, version = 1),
                    envelope.getType(),
                    envelope.getVersion(),
                    envelope.getPayload(),
                    envelope.getMetadata(),
                )
            ),
        )

        assertEquals(expectedData, events)
    }

    @Test
    fun `given 2 events with streamType, when batchReadStream with bookmark of 2, then return no results`() {
        val nextTxId = dataSourceUtil.getCurrentMaxTxId() + 1
        eventStore.append(streamType, streamId, listOf(envelope, envelope.copy(version = 2u)))

        val events = eventStore.batchReadStream(streamType, PostgresBookmark(txId = nextTxId, version = 1), limit = 1u)

        val expectedData = listOf(
            StreamEnclosedEnvelope(
                streamType,
                streamId,
                PersistedEventEnvelope(
                    PostgresBookmark(txId = nextTxId, version = 2),
                    envelope.getType(),
                    version = 2u,
                    envelope.getPayload(),
                    envelope.getMetadata(),
                ),
            ),
        )

        assertEquals(expectedData, events)
    }

    @Test
    fun `given events with different streamType, when batchReadStream, then return no results`() {
        val nextTxId = dataSourceUtil.getCurrentMaxTxId() + 1
        eventStore.append(streamType, streamId, listOf(envelope))
        eventStore.append("streamType2", streamId, listOf(envelope))

        val events = eventStore.batchReadStream(streamType, PostgresBookmark(txId = 0, version = 0), limit = 1000u)

        val expectedData = listOf(
            StreamEnclosedEnvelope(
                streamType,
                streamId,
                PersistedEventEnvelope(
                    PostgresBookmark(txId = nextTxId, version = 1),
                    envelope.getType(),
                    envelope.getVersion(),
                    envelope.getPayload(),
                    envelope.getMetadata(),
                )
            ),
        )

        assertEquals(expectedData, events)
    }

    @Nested
    inner class DifferentTableName {

        private val alternativeTableName = "alternative_schema.alt_events"

        @BeforeEach
        fun setup() {
            eventStore = PostgresEventStore(TestDataSource.Companion.dataSource, serialiser, serialiser, alternativeTableName)
        }

        @Test
        fun `given no events, when append pending events to event store, then events saved`() {
            eventStore.append(streamType, streamId, listOf(envelope))

            val query = """
            SELECT tx_id, stream_type, stream_id, event_type, version, payload, metadata
            FROM $alternativeTableName
            WHERE stream_type = '$streamType' and stream_id = '$streamId'
        """.trimIndent()

            dataSourceUtil.executeQuery(query).use { rs ->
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
                    PostgresBookmark((events[0].getBookmark() as PostgresBookmark).txId, envelope.getVersion().toInt()),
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

    @Nested
    inner class ConvenientConstructor {

        @BeforeEach
        fun setup() {
            eventStore = PostgresEventStore(TestDataSource.Companion.dataSource, serialiser)
        }

        @Test
        fun `given no events, when append pending events to event store, then events saved`() {
            eventStore.append(streamType, streamId, listOf(envelope))

            val query = """
            SELECT tx_id, stream_type, stream_id, event_type, version, payload, metadata
            FROM $eventStoreTable
            WHERE stream_type = '$streamType' AND stream_id = '$streamId'
        """.trimIndent()

            dataSourceUtil.executeQuery(query).use { rs ->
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

    }

}

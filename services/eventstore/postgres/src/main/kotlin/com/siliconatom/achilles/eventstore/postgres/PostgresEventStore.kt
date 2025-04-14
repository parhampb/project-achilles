package com.siliconatom.achilles.eventstore.postgres

import com.siliconatom.achilles.eventstore.api.*
import org.postgresql.util.PGobject
import java.sql.SQLException
import javax.sql.DataSource

const val UNIQUE_CONSTRAINT_VIOLATION_CODE = "23505"

class PostgresEventStore(
    private val dataSource: DataSource,
    private val payloadSerialiser: SerialiserPayload,
    private val metadataSerialiser: SerialiserMetadata,
    tableName: String = "event_store.events",
): EventStore, BatchReader {

    constructor(
        dataSource: DataSource,
        serialiser: FullSerialiser,
        tableName: String = "event_store.events"
    ): this(dataSource, serialiser, serialiser, tableName,)

    private val READ_STREAM_SQL = """
        SELECT tx_id, version, event_type, payload, metadata
        FROM $tableName
        WHERE stream_type = ? AND stream_id = ?
        ORDER BY version ASC
    """.trimIndent()

    private val READ_STREAM_METADATA_SQL = """
        SELECT version, event_type
        FROM $tableName
        WHERE stream_type = ? AND stream_id = ?
        ORDER BY version DESC
        LIMIT 1
    """.trimIndent()

    private val READ_FROM_BOOKMARK_SQL = """
        SELECT tx_id, version, stream_type, stream_id, event_type, payload, metadata
        FROM $tableName
        WHERE tx_id < txid_snapshot_xmin(txid_current_snapshot())
            AND (tx_id > ? OR (tx_id = ? AND version > ?))
        ORDER BY tx_id, version
        LIMIT 1000
    """.trimIndent()

    private val BATCH_READ_STREAM_SQL = """
        SELECT tx_id, version, stream_id, event_type, payload, metadata
        FROM $tableName
        WHERE tx_id < txid_snapshot_xmin(txid_current_snapshot())
            AND (tx_id > ? OR (tx_id = ? AND version > ?))
            AND stream_type = ?
        ORDER BY tx_id, version
        LIMIT ?
    """.trimIndent()

    private val READ_EVENT_STORE_PAGE_SQL = """
        SELECT tx_id, version, stream_type, stream_id, event_type, payload, metadata
        FROM $tableName
        WHERE tx_id < txid_snapshot_xmin(txid_current_snapshot())
            AND (tx_id > ? OR (tx_id = ? AND version > ?))
        ORDER BY tx_id, version
        LIMIT ?
    """.trimIndent()

    private val APPEND_STREAM_SQL = """
        INSERT INTO $tableName(tx_id, stream_type, stream_id, event_type, version, payload, metadata)
        VALUES (txid_current(), ?, ?, ?, ?, ?, ?)
    """.trimIndent()

    override fun readStream(streamType: String, streamId: String): Iterable<BookmarkedEventEnvelope> {
        val events = mutableListOf<BookmarkedEventEnvelope>()
        dataSource.connection.use { conn ->
            conn.prepareStatement(READ_STREAM_SQL).use { stmt ->
                stmt.setString(1, streamType)
                stmt.setString(2, streamId)
                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        val txId = rs.getLong("tx_id")
                        val version = rs.getInt("version")
                        val eventType = rs.getString("event_type")
                        val payload = payloadSerialiser.decode(streamType, eventType, rs.getString("payload"))
                        val metadata = metadataSerialiser.decodeMap(streamType, rs.getString("metadata"))

                        events.add(
                            PersistedEventEnvelope(
                                PostgresBookmark(txId, version),
                                eventType,
                                version.toUInt(),
                                payload,
                                metadata.toMutableMap(),
                            )
                        )
                    }
                }
            }
        }
        return events
    }

    override fun readStreamMetadata(streamType: String, streamId: String): StreamMetadata {
        dataSource.connection.use { conn ->
            conn.prepareStatement(READ_STREAM_METADATA_SQL).use { stmt ->
                stmt.setString(1, streamType)
                stmt.setString(2, streamId)
                stmt.executeQuery().use { rs ->
                    if (!rs.next()) {
                        return StreamMetadata(streamType, streamId, version = 0u, lastEventType = STREAM_METADATA_NO_LAST_EVENT_TYPE)
                    }
                    val version = rs.getInt("version")
                    val eventType = rs.getString("event_type")

                    return StreamMetadata(streamType, streamId, version.toUInt(), eventType)
                }
            }
        }
    }

    override fun fromBookmark(bookmark: Bookmark): Iterable<StreamEnclosedEnvelope> {
        if (bookmark !is PostgresBookmark) throw BookmarkNotSupportedException(bookmark)

        val events = mutableListOf<StreamEnclosedEnvelope>()
        dataSource.connection.use { conn ->
            conn.prepareStatement(READ_FROM_BOOKMARK_SQL).use { stmt ->
                stmt.setLong(1, bookmark.txId)
                stmt.setLong(2, bookmark.txId)
                stmt.setInt(3, bookmark.version)
                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        val txId = rs.getLong("tx_id")
                        val version = rs.getInt("version")
                        val streamType = rs.getString("stream_type")
                        val streamId = rs.getString("stream_id")
                        val eventType = rs.getString("event_type")
                        val payload = payloadSerialiser.decode(streamType, eventType, rs.getString("payload"))
                        val metadata = metadataSerialiser.decodeMap(streamType, rs.getString("metadata"))

                        events.add(
                            StreamEnclosedEnvelope(
                                streamType,
                                streamId,
                                PersistedEventEnvelope(
                                    PostgresBookmark(txId, version),
                                    eventType,
                                    version.toUInt(),
                                    payload,
                                    metadata.toMutableMap(),
                                )
                            )
                        )
                    }
                }
            }
        }
        return events
    }

    override fun append(streamType: String, streamId: String, events: List<EventEnvelope>) {
        if (events.isEmpty()) return

        dataSource.connection.use { conn ->
            conn.autoCommit = false
            conn.prepareStatement(APPEND_STREAM_SQL).use { stmt ->
                events.forEach {
                    val payload = PGobject()
                    payload.type = "json"
                    payload.value = payloadSerialiser.encode(streamType, it.getType(), it.getPayload())

                    val metadata = PGobject()
                    metadata.type = "json"
                    metadata.value = metadataSerialiser.encodeMap(streamType, it.getMetadata())

                    stmt.setString(1, streamType)
                    stmt.setString(2, streamId)
                    stmt.setString(3, it.getType())
                    stmt.setInt(4, it.getVersion().toInt())
                    stmt.setObject(5, payload)
                    stmt.setObject(6, metadata)

                    stmt.addBatch()
                }
                try {
                    stmt.executeBatch()
                    conn.commit()
                } catch (e: SQLException) {
                    conn.rollback()
                    if (e.sqlState == UNIQUE_CONSTRAINT_VIOLATION_CODE) {
                        throw DuplicateVersionException("duplicate version[${events.map { it.getVersion() }.joinToString(", ")}] in streamType[$streamType] and streamId[$streamId]", e)
                    }
                    throw e
                }
            }
        }
    }

    override fun streamFrom(
        bookmark: Bookmark,
        delayFunction: DelayFunction,
    ): Iterable<StreamEnclosedEnvelope> {
        return EventIterable(this::readPageEvents, bookmark, 1000, delayFunction)
    }

    override fun batchReadStream(
        streamType: String,
        bookmark: Bookmark,
        limit: UInt
    ): List<StreamEnclosedEnvelope> {
        if (bookmark !is PostgresBookmark) throw BookmarkNotSupportedException(bookmark)

        val events = mutableListOf<StreamEnclosedEnvelope>()
        dataSource.connection.use { conn ->
            conn.prepareStatement(BATCH_READ_STREAM_SQL).use { stmt ->
                stmt.setLong(1, bookmark.txId)
                stmt.setLong(2, bookmark.txId)
                stmt.setInt(3, bookmark.version)
                stmt.setString(4, streamType)
                stmt.setInt(5, limit.toInt())
                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        val txId = rs.getLong("tx_id")
                        val version = rs.getInt("version")
                        val streamId = rs.getString("stream_id")
                        val eventType = rs.getString("event_type")
                        val payload = payloadSerialiser.decode(streamType, eventType, rs.getString("payload"))
                        val metadata = metadataSerialiser.decodeMap(streamType, rs.getString("metadata"))

                        events.add(
                            StreamEnclosedEnvelope(
                                streamType,
                                streamId,
                                PersistedEventEnvelope(
                                    PostgresBookmark(txId, version),
                                    eventType,
                                    version.toUInt(),
                                    payload,
                                    metadata.toMutableMap(),
                                )
                            )
                        )
                    }
                }
            }
        }
        return events
    }

    private fun readPageEvents(bookmark: Bookmark, limit: Int): List<StreamEnclosedEnvelope> {
        if (bookmark !is PostgresBookmark) throw BookmarkNotSupportedException(bookmark)

        val events = mutableListOf<StreamEnclosedEnvelope>()
        dataSource.connection.use { conn ->
            conn.prepareStatement(READ_EVENT_STORE_PAGE_SQL).use { stmt ->
                stmt.setLong(1, bookmark.txId)
                stmt.setLong(2, bookmark.txId)
                stmt.setInt(3, bookmark.version)
                stmt.setInt(4, limit)
                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        val txId = rs.getLong("tx_id")
                        val version = rs.getInt("version")
                        val streamType = rs.getString("stream_type")
                        val streamId = rs.getString("stream_id")
                        val eventType = rs.getString("event_type")
                        val payload = payloadSerialiser.decode(streamType, eventType, rs.getString("payload"))
                        val metadata = metadataSerialiser.decodeMap(streamType, rs.getString("metadata"))

                        events.add(
                            StreamEnclosedEnvelope(
                                streamType,
                                streamId,
                                PersistedEventEnvelope(
                                    PostgresBookmark(txId, version),
                                    eventType,
                                    version.toUInt(),
                                    payload,
                                    metadata.toMutableMap(),
                                )
                            )
                        )
                    }
                }
            }
        }
        return events
    }
}

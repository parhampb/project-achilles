package com.siliconatom.achilles.dataingest.postgresrepository

import com.siliconatom.achilles.common.TimeService
import com.siliconatom.achilles.dataingest.domain.*
import com.siliconatom.achilles.dataingest.serialiser.DataIngestSerialiser
import kotlinx.serialization.json.Json
import org.postgresql.util.PGobject
import java.security.MessageDigest
import java.sql.Timestamp
import java.time.ZoneId
import java.util.*
import javax.sql.DataSource

class PostgresDataIngestRepository(
    private val writerDataSource: DataSource,
    private val readerDataSource: DataSource,
    private val timeService: TimeService,
    tableName: String = "data_ingest.data_ingest_events"
): DataIngestionRepository<PostgresDataIngestBookmark> {

    private val md5Hasher = MessageDigest.getInstance("MD5")
    private val utc = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of("UTC")))

    private val INSERT_INGEST_DATA_SQL = """
        INSERT INTO $tableName (tx_id, event_position, inserted_at, contract_id, payload, metadata, payload_hash)
            VALUES(txid_current(), ?, ?, ?, ?, ?, ?)
    """.trimIndent()

    private val READ_INGEST_DATA_PAGE_SQL = """
        SELECT tx_id, event_position, contract_id, payload, metadata
        FROM $tableName
        WHERE tx_id < txid_snapshot_xmin(txid_current_snapshot())
            AND(tx_id > ? OR (tx_id = ? AND event_position > ?))
        ORDER BY tx_id, event_position
        LIMIT ?
    """.trimIndent()

    override fun ingest(events: List<ContractEvent>) {
        if (events.isEmpty()) return;

        writerDataSource.connection.use { conn ->
            conn.autoCommit = false
            conn.prepareStatement(INSERT_INGEST_DATA_SQL).use { stmt ->
                events.forEachIndexed { index, event ->
                    stmt.setShort(1, (index + 1).toShort())
                    stmt.setTimestamp(2, Timestamp.from(timeService.now()), utc)
                    stmt.setObject(3, event.contractId)

                    val payloadJson = DataIngestSerialiser.encode(event.event)

                    val payload = PGobject()
                    payload.type = "json"
                    payload.value = payloadJson
                    stmt.setObject(4, payload)

                    val metadata = PGobject()
                    metadata.type = "json"
                    metadata.value = "{}"
                    stmt.setObject(5, metadata)

                    val payloadHash = md5Hasher.digest(payloadJson.encodeToByteArray())
                        .joinToString(separator = "") { byte -> "%02x".format(byte) }

                    stmt.setString(6, payloadHash)

                    stmt.addBatch()
                }

                stmt.executeBatch()
                conn.commit()
            }
        }
    }

    override fun streamFrom(bookmark: DataIngestionBookmark<PostgresDataIngestBookmark>): Iterable<EnclosedContractEvent<PostgresDataIngestBookmark>> {
        return DataIngestIterable(this::readPageEvents, bookmark.get(), 1000)
    }

    override fun batchRead(
        bookmark: DataIngestionBookmark<PostgresDataIngestBookmark>,
        limit: UInt
    ): List<EnclosedContractEvent<PostgresDataIngestBookmark>> {
        return readPageEvents(bookmark.get(), limit.toInt())
    }

    private fun readPageEvents(bookmark: PostgresDataIngestBookmark, limit: Int): List<EnclosedContractEvent<PostgresDataIngestBookmark>> {
        val events = mutableListOf<EnclosedContractEvent<PostgresDataIngestBookmark>>()
        readerDataSource.connection.use { conn ->
            conn.prepareStatement(READ_INGEST_DATA_PAGE_SQL).use { stmt ->
                stmt.setLong(1, bookmark.get().txId)
                stmt.setLong(2, bookmark.get().txId)
                stmt.setInt(3, bookmark.get().eventPosition)
                stmt.setInt(4, limit)
                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        val eventPayloadString = rs.getString("payload")
                        val eventMetadataString = rs.getString("metadata")

                        val eventPayloadJson = Json.parseToJsonElement(eventPayloadString)
                        val eventMetadataJson = Json.parseToJsonElement(eventMetadataString)

                        val event = DataIngestSerialiser.decode(eventPayloadJson)
                        val metadata = DataIngestSerialiser.decode(eventMetadataJson)

                        val eventBookmark = PostgresDataIngestBookmark(
                            rs.getLong("tx_id"),
                            rs.getInt("event_position"),
                        )

                        events.add(
                            EnclosedContractEvent(
                                UUID.fromString(rs.getString("contract_id")),
                                event,
                                eventBookmark,
                                metadata,
                            )
                        )
                    }
                }
            }
        }
        return events
    }

}

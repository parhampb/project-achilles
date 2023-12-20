package com.siliconatom.achilles.segmentprocessor.postgresrepository

import com.siliconatom.achilles.common.TimeService
import com.siliconatom.achilles.segment.domain.Segment
import com.siliconatom.achilles.segmentprocessor.domain.SegmentDataProcessorRepository
import kotlinx.serialization.json.Json
import org.postgresql.util.PGobject
import java.sql.Timestamp
import java.time.ZoneId
import java.util.*
import javax.sql.DataSource

class PostgresRepository(
    private val dataSource: DataSource,
    private val timeService: TimeService,
    tableName: String = "segment_processor.grouping_key_segments",
): SegmentDataProcessorRepository {

    private val utc = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of("UTC")))

    private val LOAD_SQL = """
        SELECT payload
        FROM $tableName
        WHERE segment_id = ? AND grouping_keys = ?
        LIMIT 1
    """.trimIndent()

    private val PROGRESS_SQL = """
        INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload)
        VALUES (?, ?, '{}'::jsonb, ?)
        ON CONFLICT ON CONSTRAINT grouping_key_segments_pkey DO UPDATE SET payload = excluded.payload || $tableName.payload
    """.trimIndent() // in the values section, the ending comma gets added in through code before the false value

    private val SAVE_SQL = """
        INSERT INTO $tableName (segment_id, grouping_keys, entered_at, entered_at_tx_id, metadata, payload)
        VALUES (?, ?, ?, txid_current(), '{}'::jsonb, ?)
        ON CONFLICT ON CONSTRAINT grouping_key_segments_pkey DO UPDATE SET 
            entered_at = excluded.entered_at,
            entered_at_tx_id = excluded.entered_at_tx_id,
            payload = excluded.payload || $tableName.payload
    """.trimIndent() // in the values section, the ending comma gets added in through code before the false value

    override fun load(segment: Segment, groupingKeys: List<Any>): Map<String, Any> {
        dataSource.connection.use { conn ->
            conn.prepareStatement(LOAD_SQL).use { stmt ->

                stmt.setObject(1, segment.id)
                stmt.setString(2, GroupingKeysSerialiser.encode(groupingKeys))

                stmt.executeQuery().use { rs ->
                    if (!rs.next()) {
                        return emptyMap()
                    }

                    val payloadJsonString = rs.getString("payload")
                    val payloadJsonElement = Json.parseToJsonElement(payloadJsonString)

                    val payload = PayloadSerialiser.decode(payloadJsonElement)

                    return payload
                }
            }
        }
    }

    override fun progress(segment: Segment, groupingKeys: List<Any>, newFields: Map<String, Any?>) {
        dataSource.connection.use { conn ->
            conn.prepareStatement(PROGRESS_SQL).use { stmt ->

                val payloadJsonString = PayloadSerialiser.encode(newFields)

                val payload = PGobject()
                payload.type = "jsonb"
                payload.value = payloadJsonString

                stmt.setObject(1, segment.id)
                stmt.setString(2, GroupingKeysSerialiser.encode(groupingKeys))
                stmt.setObject(3, payload)

                stmt.executeUpdate()
            }
        }
    }

    override fun save(segment: Segment, groupingKeys: List<Any>, fields: Map<String, Any?>) {
        dataSource.connection.use { conn ->
            conn.prepareStatement(SAVE_SQL).use { stmt ->
                val payloadJsonString = PayloadSerialiser.encode(fields)

                val payload = PGobject()
                payload.type = "jsonb"
                payload.value = payloadJsonString

                stmt.setObject(1, segment.id)
                stmt.setString(2, GroupingKeysSerialiser.encode(groupingKeys))
                stmt.setTimestamp(3, Timestamp.from(timeService.now()), utc)
                stmt.setObject(4, payload)

                stmt.executeUpdate()
            }
        }
    }
}

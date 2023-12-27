package com.siliconatom.achilles.segmentprocessor.postgresrepository

import com.siliconatom.achilles.common.TimeService
import com.siliconatom.achilles.common.serialiser.GroupingKeysSerialiser
import com.siliconatom.achilles.segment.domain.Segment
import com.siliconatom.achilles.segmentprocessor.domain.SegmentDataProcessorRepository
import com.siliconatom.achilles.segmentprocessor.domain.SegmentEventPayload
import com.siliconatom.achilles.segmentprocessor.domain.SegmentGroup
import kotlinx.serialization.json.Json
import org.postgresql.util.PGobject
import java.sql.Timestamp
import java.time.ZoneId
import java.util.*
import javax.sql.DataSource

class PostgresRepository(
    private val dataSource: DataSource,
    private val timeService: TimeService,
    private val tableName: String = "segment_processor.grouping_key_segments",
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
    """.trimIndent()

    private val SAVE_SQL = """
        INSERT INTO $tableName (segment_id, grouping_keys, entered_at, entered_at_tx_id, metadata, payload)
        VALUES (?, ?, ?, txid_current(), '{}'::jsonb, ?)
        ON CONFLICT ON CONSTRAINT grouping_key_segments_pkey DO UPDATE SET 
            entered_at = excluded.entered_at,
            entered_at_tx_id = excluded.entered_at_tx_id,
            payload = excluded.payload || $tableName.payload
    """.trimIndent()

    private fun createBatchLoadSql(segmentGroupsMap: Map<UUID, MutableSet<List<Any>>>): String {
        val whereClause = segmentGroupsMap.entries.joinToString(separator = " OR ") {
            "(segment_id = ? AND (${it.value.joinToString(separator = " OR ") { "grouping_keys = ?" }}))"
        }

        return """
            SELECT segment_id, grouping_keys, payload
            FROM $tableName
            WHERE $whereClause
        """
    }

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

    override fun progress(newFields: Map<SegmentGroup, SegmentEventPayload>) {
        if (newFields.isEmpty()) return

        dataSource.connection.use { conn ->
            conn.autoCommit = false

            conn.prepareStatement(PROGRESS_SQL).use { stmt ->
                newFields.entries.forEach {
                    val segment = it.key.segment
                    val groupingKeys = it.key.groupingKey

                    val addedFields = it.value

                    val payloadJsonString = PayloadSerialiser.encode(addedFields)

                    val payload = PGobject()
                    payload.type = "jsonb"
                    payload.value = payloadJsonString

                    stmt.setObject(1, segment.id)
                    stmt.setString(2, GroupingKeysSerialiser.encode(groupingKeys))
                    stmt.setObject(3, payload)

                    stmt.addBatch()
                }

                stmt.executeBatch()
                conn.commit()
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

    override fun save(fields: Map<SegmentGroup, SegmentEventPayload>) {
        if (fields.isEmpty()) return

        dataSource.connection.use { conn ->
            conn.autoCommit = false

            conn.prepareStatement(SAVE_SQL).use { stmt ->
                fields.entries.forEach {
                    val segment = it.key.segment
                    val groupingKeys = it.key.groupingKey

                    val savedFields = it.value

                    val payloadJsonString = PayloadSerialiser.encode(savedFields)

                    val payload = PGobject()
                    payload.type = "jsonb"
                    payload.value = payloadJsonString

                    stmt.setObject(1, segment.id)
                    stmt.setString(2, GroupingKeysSerialiser.encode(groupingKeys))
                    stmt.setTimestamp(3, Timestamp.from(timeService.now()), utc)
                    stmt.setObject(4, payload)

                    stmt.addBatch()
                }

                stmt.executeBatch()
                conn.commit()
            }
        }
    }

    override fun batchLoad(segmentGroups: List<SegmentGroup>): Map<SegmentGroup, SegmentEventPayload> {
        val segmentGroupMapping = segmentGroups.associateBy { it.segment.id }
        // UUID key here is the segment id
        val segmentGroupsMap = mutableMapOf<UUID, MutableSet<List<Any>>>()
        segmentGroups.forEach {
            val groupingMap = segmentGroupsMap.computeIfAbsent(it.segment.id) { mutableSetOf() }
            groupingMap.add(it.groupingKey)
        }

        val loadedSegmentGroups = mutableMapOf<SegmentGroup, SegmentEventPayload>()
        segmentGroups.forEach {
            loadedSegmentGroups[it] = emptyMap()
        }

        dataSource.connection.use { conn ->
            val querySQL = createBatchLoadSql(segmentGroupsMap)
            conn.prepareStatement(querySQL).use { stmt ->

                var index = 1
                segmentGroupsMap.entries.forEach {
                    stmt.setObject(index++, it.key)
                    it.value.forEach { groupingKeys ->
                        stmt.setString(index++, GroupingKeysSerialiser.encode(groupingKeys))
                    }
                }

                stmt.executeQuery().use { rs ->
                    while(rs.next()) {
                        val payloadJsonString = rs.getString("payload")
                        val payloadJsonElement = Json.parseToJsonElement(payloadJsonString)

                        val payload = PayloadSerialiser.decode(payloadJsonElement)

                        val segmentId = UUID.fromString(rs.getString("segment_id"))
                        val segment = segmentGroupMapping[segmentId]!!.segment

                        val groupingKeyJsonString = rs.getString("grouping_keys")
                        val groupingKeyJsonElement = Json.parseToJsonElement(groupingKeyJsonString)
                        val groupingKey = GroupingKeysSerialiser.decode(groupingKeyJsonElement)

                        val segmentGroup = SegmentGroup(segment, groupingKey)

                        loadedSegmentGroups[segmentGroup] = payload
                    }
                }
            }
        }

        return loadedSegmentGroups
    }
}

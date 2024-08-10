package com.siliconatom.achilles.segmentprocessor.postgresrepository

import com.siliconatom.achilles.common.TimeService
import com.siliconatom.achilles.common.serialiser.GroupingKeysSerialiser
import com.siliconatom.achilles.segment.domain.Segment
import com.siliconatom.achilles.segmentprocessor.domain.*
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

    private val PROGRESS_SQL = """
        INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload, state)
        VALUES (?, ?, '{}'::jsonb, ?, ?)
        ON CONFLICT ON CONSTRAINT grouping_key_segments_pkey DO UPDATE SET 
            payload = excluded.payload || $tableName.payload,
            state = $tableName.state || excluded.state
    """.trimIndent()

    private val SAVE_ENTRY_SQL = """
        INSERT INTO $tableName (cdc_tx_id, cdc_index, segment_id, grouping_keys, entered_at, metadata, payload, state)
        VALUES (txid_current(), ?, ?, ?, ?, '{}'::jsonb, ?, '{}'::jsonb)
        ON CONFLICT ON CONSTRAINT grouping_key_segments_pkey DO UPDATE SET 
            entered_at = excluded.entered_at,
            cdc_tx_id = excluded.cdc_tx_id,
            cdc_index = excluded.cdc_index,
            payload = excluded.payload || $tableName.payload
    """.trimIndent()

    private val SAVE_EXIT_SQL = """
        INSERT INTO $tableName (cdc_tx_id, cdc_index, segment_id, grouping_keys, exited_at, metadata, payload, state)
        VALUES (txid_current(), ?, ?, ?, ?, '{}'::jsonb, ?, '{}'::jsonb)
        ON CONFLICT ON CONSTRAINT grouping_key_segments_pkey DO UPDATE SET 
            exited_at = excluded.exited_at,
            cdc_tx_id = excluded.cdc_tx_id,
            cdc_index = excluded.cdc_index,
            payload = excluded.payload || $tableName.payload
    """.trimIndent()

    private fun createBatchLoadSql(groupingKeysCount: Int): String {
        return """
            SELECT grouping_keys, payload, state, entered_at, exited_at
            FROM $tableName
            WHERE segment_id = ? AND grouping_keys IN (?${", ?".repeat(groupingKeysCount - 1)})
        """.trimIndent()
    }

    private fun createBatchLoadSql(segmentGroupsMap: Map<UUID, MutableSet<List<Any>>>): String {
        val whereClause = segmentGroupsMap.entries.joinToString(separator = " OR ") {
            "(segment_id = ? AND (${it.value.joinToString(separator = " OR ") { "grouping_keys = ?" }}))"
        }

        return """
            SELECT segment_id, grouping_keys, payload, state, entered_at, exited_at
            FROM $tableName
            WHERE $whereClause
        """
    }

    override fun progress(newFields: Map<SegmentGroup, SegmentEventPayload>, stateUpdates: Map<SegmentGroup, SegmentStatePayload>) {
        if (newFields.isEmpty() && stateUpdates.isEmpty()) return

        dataSource.connection.use { conn ->
            conn.autoCommit = false

            val savingList = newFields.mapValues { PayloadStatePair(it.value, emptyMap()) }.toMutableMap()
            stateUpdates.forEach {
                val savingItem = savingList.computeIfAbsent(it.key) { PayloadStatePair(emptyMap(), emptyMap()) }
                savingItem.state = it.value
            }

            conn.prepareStatement(PROGRESS_SQL).use { stmt ->

                savingList.entries.forEach {
                    val segment = it.key.segment
                    val groupingKeys = it.key.groupingKey

                    val addedFields = it.value.payload

                    val payloadJsonString = PayloadSerialiser.encode(addedFields)

                    val payload = PGobject()
                    payload.type = "jsonb"
                    payload.value = payloadJsonString

                    val updatedStateFields = it.value.state
                    val stateJsonString = PayloadSerialiser.encode(updatedStateFields)

                    val state = PGobject()
                    state.type = "jsonb"
                    state.value = stateJsonString

                    stmt.setObject(1, segment.id)
                    stmt.setString(2, GroupingKeysSerialiser.encode(groupingKeys))
                    stmt.setObject(3, payload)
                    stmt.setObject(4, state)

                    stmt.addBatch()
                }

                stmt.executeBatch()
                conn.commit()
            }
        }
    }

    override fun saveEntry(fields: Map<SegmentGroup, SegmentEventPayload>) {
        if (fields.isEmpty()) return

        dataSource.connection.use { conn ->
            conn.autoCommit = false

            conn.prepareStatement(SAVE_ENTRY_SQL).use { stmt ->
                fields.entries.forEachIndexed { index, it ->
                    val segment = it.key.segment
                    val groupingKeys = it.key.groupingKey

                    val savedFields = it.value

                    val payloadJsonString = PayloadSerialiser.encode(savedFields)

                    val payload = PGobject()
                    payload.type = "jsonb"
                    payload.value = payloadJsonString

                    stmt.setLong(1, index + 1L)
                    stmt.setObject(2, segment.id)
                    stmt.setString(3, GroupingKeysSerialiser.encode(groupingKeys))
                    stmt.setTimestamp(4, Timestamp.from(timeService.now()), utc)
                    stmt.setObject(5, payload)

                    stmt.addBatch()
                }

                stmt.executeBatch()
                conn.commit()
            }
        }
    }

    override fun saveExit(fields: Map<SegmentGroup, SegmentEventPayload>) {
        if (fields.isEmpty()) return

        dataSource.connection.use { conn ->
            conn.autoCommit = false

            conn.prepareStatement(SAVE_EXIT_SQL).use { stmt ->
                fields.entries.forEachIndexed { index, it ->
                    val segment = it.key.segment
                    val groupingKeys = it.key.groupingKey

                    val savedFields = it.value

                    val payloadJsonString = PayloadSerialiser.encode(savedFields)

                    val payload = PGobject()
                    payload.type = "jsonb"
                    payload.value = payloadJsonString

                    stmt.setLong(1, index + 1L)
                    stmt.setObject(2, segment.id)
                    stmt.setString(3, GroupingKeysSerialiser.encode(groupingKeys))
                    stmt.setTimestamp(4, Timestamp.from(timeService.now()), utc)
                    stmt.setObject(5, payload)

                    stmt.addBatch()
                }

                stmt.executeBatch()
                conn.commit()
            }
        }
    }

    override fun batchLoad(segmentGroups: List<SegmentGroup>): Map<SegmentGroup, SegmentGroupPayloadResult> {
        if (segmentGroups.isEmpty()) return emptyMap()

        val segmentGroupMapping = segmentGroups.associateBy { it.segment.id }
        // UUID key here is the segment id
        val segmentGroupsMap = mutableMapOf<UUID, MutableSet<List<Any>>>()
        segmentGroups.forEach {
            val groupingMap = segmentGroupsMap.computeIfAbsent(it.segment.id) { mutableSetOf() }
            groupingMap.add(it.groupingKey)
        }

        val loadedSegmentGroups = mutableMapOf<SegmentGroup, SegmentGroupPayloadResult>()
        segmentGroups.forEach {
            loadedSegmentGroups[it] = SegmentGroupPayloadResult(eventPayload = emptyMap(), statePayload = emptyMap(), currentStatus = SegmentGroupStatus.PENDING)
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

                        val stateJsonString = rs.getString("state")
                        val stateJsonElement = Json.parseToJsonElement(stateJsonString)
                        val state = PayloadSerialiser.decode(stateJsonElement)

                        val enteredAtTimestamp = rs.getTimestamp("entered_at")
                        val exitedAtTimestamp = rs.getTimestamp("exited_at")

                        val currentStatus = if (exitedAtTimestamp != null) {
                            SegmentGroupStatus.EXITED
                        } else if (enteredAtTimestamp != null) {
                            SegmentGroupStatus.ENTERED
                        } else {
                            SegmentGroupStatus.PENDING
                        }

                        val segmentId = UUID.fromString(rs.getString("segment_id"))
                        val segment = segmentGroupMapping[segmentId]!!.segment

                        val groupingKeyJsonString = rs.getString("grouping_keys")
                        val groupingKeyJsonElement = Json.parseToJsonElement(groupingKeyJsonString)
                        val groupingKey = GroupingKeysSerialiser.decode(groupingKeyJsonElement)

                        val segmentGroup = SegmentGroup(segment, groupingKey)

                        loadedSegmentGroups[segmentGroup] = SegmentGroupPayloadResult(payload, state, currentStatus)
                    }
                }
            }
        }

        return loadedSegmentGroups
    }

    override fun batchLoad(segment: Segment, groupingKeys: Set<List<Any>>): Map<List<Any>, SegmentGroupPayloadResult> {
        if (groupingKeys.isEmpty()) return emptyMap()

        val results = mutableMapOf<List<Any>, SegmentGroupPayloadResult>()

        dataSource.connection.use { conn ->
            conn.prepareStatement(createBatchLoadSql(groupingKeys.size)).use { stmt ->
                stmt.setObject(1, segment.id)

                var position = 2
                groupingKeys.forEach { groupingKey ->
                    val groupingKeyEncoded = GroupingKeysSerialiser.encode(groupingKey)
                    stmt.setString(position++, groupingKeyEncoded)
                }

                stmt.executeQuery().use { rs ->
                    while(rs.next()) {
                        val payloadJsonString = rs.getString("payload")
                        val payloadJsonElement = Json.parseToJsonElement(payloadJsonString)
                        val payload = PayloadSerialiser.decode(payloadJsonElement)

                        val stateJsonString = rs.getString("state")
                        val stateJsonElement = Json.parseToJsonElement(stateJsonString)
                        val state = PayloadSerialiser.decode(stateJsonElement)

                        val enteredAtTimestamp = rs.getTimestamp("entered_at")
                        val exitedAtTimestamp = rs.getTimestamp("exited_at")

                        val currentStatus = if (exitedAtTimestamp != null) {
                            SegmentGroupStatus.EXITED
                        } else if (enteredAtTimestamp != null) {
                            SegmentGroupStatus.ENTERED
                        } else {
                            SegmentGroupStatus.PENDING
                        }

                        val groupingKeyJsonString = rs.getString("grouping_keys")
                        val groupingKeyJsonElement = Json.parseToJsonElement(groupingKeyJsonString)
                        val groupingKey = GroupingKeysSerialiser.decode(groupingKeyJsonElement)

                        results[groupingKey] = SegmentGroupPayloadResult(payload, state, currentStatus)
                    }
                }
            }
        }

        return results
    }

    private data class PayloadStatePair(
        var payload: SegmentEventPayload,
        var state: SegmentStatePayload,
    )
}

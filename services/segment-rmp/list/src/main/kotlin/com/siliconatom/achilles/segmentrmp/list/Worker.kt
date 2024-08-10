package com.siliconatom.achilles.segmentrmp.list

import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.eventstore.api.StreamEnclosedEnvelope
import com.siliconatom.achilles.segment.domain.*
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import org.postgresql.util.PGobject
import java.util.*
import javax.sql.DataSource

class Worker<T>(
    private val dataSource: DataSource,
    tableName: String = "segments.segments_list_rm",
) {

    private val json = Json.Default

    private val CREATE_SEGMENT_SQL = """
        INSERT INTO $tableName (segment_id, name, description, grouping_keys, constraint_fields, constraint_rules)
        VALUES (?, ?, ?, '[]'::jsonb, '{}'::jsonb, '[]'::jsonb)
    """.trimIndent()

    private val SET_SEGMENT_GROUPING_KEYS_SQL = """
        UPDATE $tableName
        SET grouping_keys = ?
        WHERE segment_id = ?
    """.trimIndent()

    private val ADD_SEGMENT_FIELD_CONSTRAINTS_SQL = """
        UPDATE $tableName
        SET constraint_fields = constraint_fields || ?
        WHERE segment_id = ?
    """.trimIndent()

    private val SET_SEGMENT_CONSTRAINT_RULES_SQL = """
        UPDATE $tableName
        SET constraint_rules = ?
        WHERE segment_id = ?
    """.trimIndent()

    fun process(event: StreamEnclosedEnvelope<T>) {
        if (event.streamType != SEGMENT_STREAM) return

        val segmentId = UUID.fromString(event.streamId)
        when (SegmentEvents.valueOf(event.bookmarkedEventEnvelope.getType())) {
            SegmentEvents.CREATE_SEGMENT_EVENT -> createSegment(segmentId, event.bookmarkedEventEnvelope.getPayload())
            SegmentEvents.GROUPING_KEY_ADDED_EVENT -> addGroupingKeys(segmentId, event.bookmarkedEventEnvelope.getPayload())
            SegmentEvents.ADD_CONSTRAINT_EVENT -> addFieldEntryConstraint(segmentId, event.bookmarkedEventEnvelope.getPayload())
            SegmentEvents.SET_CONSTRAINT_RULES_ENGINE_EVENT -> setConstraintRules(segmentId, event.bookmarkedEventEnvelope.getPayload())
            SegmentEvents.REQUEST_SEGMENT_DATA_RESET_EVENT -> {}
        }
    }

    private fun createSegment(segmentId: UUID, payload: SegmentCreatedEvent) {
        dataSource.connection.use { conn ->
            conn.prepareStatement(CREATE_SEGMENT_SQL).use { stmt ->
                stmt.setObject(1, segmentId)
                stmt.setString(2, payload.name)
                stmt.setString(3, payload.description)

                stmt.executeUpdate()
            }
        }
    }

    private fun addGroupingKeys(segmentId: UUID, payload: SegmentGroupingKeyAddedEvent) {
        dataSource.connection.use { conn ->
            conn.prepareStatement(SET_SEGMENT_GROUPING_KEYS_SQL).use { stmt ->
                val groupingKeys = PGobject()
                groupingKeys.type = "jsonb"
                groupingKeys.value = json.encodeToString(
                    ListSerializer(ContractField.serializer()),
                    payload.groupingKeys.map { it.contractField }
                )

                stmt.setObject(1, groupingKeys)
                stmt.setObject(2, segmentId)

                stmt.executeUpdate()
            }
        }
    }

    private fun addFieldEntryConstraint(segmentId: UUID, payload: SegmentAddEntryConstraintEvent) {
        dataSource.connection.use { conn ->
            conn.prepareStatement(ADD_SEGMENT_FIELD_CONSTRAINTS_SQL).use { stmt ->
                val addedFields = PGobject()
                addedFields.type = "jsonb"
                addedFields.value = json.encodeToString(
                    MapSerializer(String.serializer(), SegmentConstraint.serializer()),
                    mapOf(Pair(
                        payload.constraint.id,
                        payload.constraint,
                    ))
                )

                stmt.setObject(1, addedFields)
                stmt.setObject(2, segmentId)

                stmt.executeUpdate()
            }
        }
    }

    private fun setConstraintRules(segmentId: UUID, payload: SegmentSetConstraintRulesEngineEvent) {
        dataSource.connection.use { conn ->
            conn.prepareStatement(SET_SEGMENT_CONSTRAINT_RULES_SQL).use { stmt ->
                val addedFields = PGobject()
                addedFields.type = "jsonb"
                addedFields.value = json.encodeToString(ListSerializer(ConstraintRule.serializer()), payload.rules)

                stmt.setObject(1, addedFields)
                stmt.setObject(2, segmentId)

                stmt.executeUpdate()
            }
        }
    }

}

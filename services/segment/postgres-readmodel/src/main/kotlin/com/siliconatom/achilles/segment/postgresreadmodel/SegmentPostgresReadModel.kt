package com.siliconatom.achilles.segment.postgresreadmodel

import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.segment.domain.*
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.util.*
import javax.sql.DataSource

class SegmentPostgresReadModel(
    private val readerDataSource: DataSource,
    tableName: String = "segments.segments_list_rm"
): SegmentRMRepository {

    private val GET_SEGMENT_SQL = """
        SELECT name, description, grouping_keys, constraint_fields, constraint_rules
        FROM $tableName
        WHERE segment_id = ?
        LIMIT 1
    """.trimIndent()

    private val GET_ALL_SEGMENTS_SQL = """
        SELECT segment_id, name, description, grouping_keys, constraint_fields, constraint_rules
        FROM $tableName
    """.trimIndent()

    override fun getSegment(segmentId: UUID): Segment {
        readerDataSource.connection.use { conn ->
            conn.prepareStatement(GET_SEGMENT_SQL).use { stmt ->
                stmt.setObject(1, segmentId)
                stmt.executeQuery().use { rs ->
                    if (!rs.next()) {
                        throw IllegalArgumentException()
                    }

                    val groupingKeysList = Json.decodeFromString(
                        ListSerializer(ContractField.serializer()),
                        rs.getString("grouping_keys"),
                    )
                    val groupingKeys = groupingKeysList.map { SegmentGroupingKey(it) }

                    val constraintFieldsMap = Json.decodeFromString(
                        MapSerializer(String.serializer(), SegmentConstraint.serializer()),
                        rs.getString("constraint_fields"),
                    )
                    val constraintFields = constraintFieldsMap.values.toSet()

                    val constraintRules = Json.decodeFromString(
                        ListSerializer(ConstraintRule.serializer()),
                        rs.getString("constraint_rules"),
                    )

                    return Segment(
                        segmentId,
                        rs.getString("name"),
                        rs.getString("description"),
                        groupingKeys,
                        constraintFields,
                        constraintRules,
                    )
                }
            }
        }
    }

    override fun getAll(): Collection<Segment> {
        val segments = mutableListOf<Segment>()
        readerDataSource.connection.use { conn ->
            conn.prepareStatement(GET_ALL_SEGMENTS_SQL).use { stmt ->
                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        val groupingKeysList = Json.decodeFromString(
                            ListSerializer(ContractField.serializer()),
                            rs.getString("grouping_keys"),
                        )
                        val groupingKeys = groupingKeysList.map { SegmentGroupingKey(it) }

                        val constraintFieldsMap = Json.decodeFromString(
                            MapSerializer(String.serializer(), SegmentConstraint.serializer()),
                            rs.getString("constraint_fields"),
                        )
                        val constraintFields = constraintFieldsMap.values.toSet()

                        val constraintRules = Json.decodeFromString(
                            ListSerializer(ConstraintRule.serializer()),
                            rs.getString("constraint_rules"),
                        )

                        segments.add(
                            Segment(
                                UUID.fromString(rs.getString("segment_id")),
                                rs.getString("name"),
                                rs.getString("description"),
                                groupingKeys,
                                constraintFields,
                                constraintRules,
                            )
                        )
                    }
                }
            }
        }
        return segments
    }

}
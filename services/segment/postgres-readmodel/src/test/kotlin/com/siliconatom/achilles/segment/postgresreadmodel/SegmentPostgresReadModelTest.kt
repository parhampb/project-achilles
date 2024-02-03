package com.siliconatom.achilles.segment.postgresreadmodel

import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.contract.domain.ContractFieldType
import com.siliconatom.achilles.segment.domain.Segment
import com.siliconatom.achilles.segment.domain.SegmentConstraint
import com.siliconatom.achilles.segment.domain.SegmentConstraintOperator
import com.siliconatom.achilles.segment.domain.SegmentGroupingKey
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.*
import kotlin.test.assertEquals

class SegmentPostgresReadModelTest {

    private lateinit var readModel: SegmentPostgresReadModel

    private val segmentId = UUID.randomUUID()

    @BeforeEach
    fun setup() {
        val dataSource = TestDataSource.prepare()
        readModel = SegmentPostgresReadModel(dataSource)
    }

    @Test
    fun `given segment does not exist, when getSegment is called, then throw IllegalArgumentException`() {
        val e = assertThrows<IllegalArgumentException> {
            readModel.getSegment(segmentId)
        }
    }

    @Test
    fun `given segment does exist, when getSegment is called, then return Segment model`() {
        val contractId = UUID.randomUUID()

        TestDataSource.executeUpdate("""
            INSERT INTO segments.segments_list_rm (segment_id, name, description, grouping_keys, entry_constraint_fields, exit_constraint_fields)
            VALUES ('$segmentId', 'segment name', 'segment description', '[
                {"name":"fieldD","type":"STRING"},
                {"name":"fieldE","type":"INTEGER"}
            ]'::jsonb,
            '{
                "fieldA":{
                    "contractId": "$contractId",
                    "contractField": {"name":"fieldA","type":"STRING"},
                    "operator": "EQUAL",
                    "value": "test1"
                },
                "fieldB":{
                    "contractId": "$contractId",
                    "contractField": {"name":"fieldB","type":"INTEGER"},
                    "operator": "GREATER_THAN",
                    "value": "500"
                }
            }'::jsonb,
            '{
                "fieldC": {
                    "contractId": "$contractId",
                    "contractField": {"name":"fieldC","type":"BOOLEAN"},
                    "operator": "EQUAL",
                    "value": "true"
                },
                "fieldD": {
                    "contractId": "$contractId",
                    "contractField": {"name":"fieldD","type":"DECIMAL"},
                    "operator": "SUM_GREATER_THAN",
                    "value": "12.5"
                }
            }'::jsonb)
        """.trimIndent())

        val actual = readModel.getSegment(segmentId)

        val expected = Segment(
            segmentId,
            "segment name",
            "segment description",
            groupingKeys = listOf(
                SegmentGroupingKey(ContractField("fieldD", ContractFieldType.STRING)),
                SegmentGroupingKey(ContractField("fieldE", ContractFieldType.INTEGER)),
            ),
            entryConstraintFields = setOf(
                SegmentConstraint(
                    contractId.toString(),
                    ContractField("fieldA", ContractFieldType.STRING),
                    SegmentConstraintOperator.EQUAL,
                    value = "test1",
                ),
                SegmentConstraint(
                    contractId.toString(),
                    ContractField("fieldB", ContractFieldType.INTEGER),
                    SegmentConstraintOperator.GREATER_THAN,
                    value = "500",
                ),
            ),
            exitConstraintFields = setOf(
                SegmentConstraint(
                    contractId.toString(),
                    ContractField("fieldC", ContractFieldType.BOOLEAN),
                    SegmentConstraintOperator.EQUAL,
                    value = "true",
                ),
                SegmentConstraint(
                    contractId.toString(),
                    ContractField("fieldD", ContractFieldType.DECIMAL),
                    SegmentConstraintOperator.SUM_GREATER_THAN,
                    value = "12.5",
                ),
            ),
        )

        assertEquals(expected, actual)
    }

    @Test
    fun `given no segments, when getAll called, then return empty list`() {
        val actual = readModel.getAll()

        assertEquals(emptyList(), actual)
    }

    @Test
    fun `given multiple segments, when getAll called, then return all segments`() {
        val contractId = UUID.randomUUID()
        val segmentId2 = UUID.randomUUID()

        TestDataSource.executeUpdate("""
            INSERT INTO segments.segments_list_rm (segment_id, name, description, grouping_keys, entry_constraint_fields, exit_constraint_fields)
            VALUES ('$segmentId', 'segment name 1', 'segment description 1', '[
                {"name":"fieldE","type":"STRING"}
            ]'::jsonb,
            '{
                "fieldA":{
                    "contractId": "$contractId",
                    "contractField": {"name":"fieldA","type":"STRING"},
                    "operator": "EQUAL",
                    "value": "test1"
                }
            }'::jsonb,
            '{
                "fieldB":{
                    "contractId": "$contractId",
                    "contractField": {"name":"fieldB","type":"BOOLEAN"},
                    "operator": "EQUAL",
                    "value": "true"
                }
            }'::jsonb),
            ('$segmentId2', 'segment name 2', 'segment description 2', '[
                {"name":"fieldE","type":"STRING"}
            ]'::jsonb,
            '{
                "fieldC":{
                    "contractId": "$contractId",
                    "contractField": {"name":"fieldC","type":"STRING"},
                    "operator": "EQUAL",
                    "value": "test1"
                }
            }'::jsonb,
            '{
                "fieldD":{
                    "contractId": "$contractId",
                    "contractField": {"name":"fieldD","type":"BOOLEAN"},
                    "operator": "EQUAL",
                    "value": "true"
                }
            }'::jsonb)
        """.trimIndent())

        val actual = readModel.getAll()

        val expected = listOf(
            Segment(
                segmentId,
                "segment name 1",
                "segment description 1",
                groupingKeys = listOf(
                    SegmentGroupingKey(ContractField("fieldE", ContractFieldType.STRING)),
                ),
                entryConstraintFields = setOf(
                    SegmentConstraint(
                        contractId.toString(),
                        ContractField("fieldA", ContractFieldType.STRING),
                        SegmentConstraintOperator.EQUAL,
                        value = "test1",
                    ),
                ),
                exitConstraintFields = setOf(
                    SegmentConstraint(
                        contractId.toString(),
                        ContractField("fieldB", ContractFieldType.BOOLEAN),
                        SegmentConstraintOperator.EQUAL,
                        value = "true",
                    ),
                ),
            ),
            Segment(
                segmentId2,
                "segment name 2",
                "segment description 2",
                groupingKeys = listOf(
                    SegmentGroupingKey(ContractField("fieldE", ContractFieldType.STRING)),
                ),
                entryConstraintFields = setOf(
                    SegmentConstraint(
                        contractId.toString(),
                        ContractField("fieldC", ContractFieldType.STRING),
                        SegmentConstraintOperator.EQUAL,
                        value = "test1",
                    ),
                ),
                exitConstraintFields = setOf(
                    SegmentConstraint(
                        contractId.toString(),
                        ContractField("fieldD", ContractFieldType.BOOLEAN),
                        SegmentConstraintOperator.EQUAL,
                        value = "true",
                    ),
                ),
            ),
        )

        assertEquals(expected, actual)
    }

}
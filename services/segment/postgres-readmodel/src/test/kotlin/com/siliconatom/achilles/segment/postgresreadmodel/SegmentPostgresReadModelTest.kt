package com.siliconatom.achilles.segment.postgresreadmodel

import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.contract.domain.ContractFieldType
import com.siliconatom.achilles.segment.domain.*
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
            INSERT INTO segments.segments_list_rm (segment_id, name, description, grouping_keys, constraint_fields, constraint_rules)
            VALUES ('$segmentId', 'segment name', 'segment description', '[
                {"name":"fieldD","type":"STRING"},
                {"name":"fieldE","type":"INTEGER"}
            ]'::jsonb,
            '{
                "constraintId":{
                    "id": "constraintId",
                    "contractId": "$contractId",
                    "contractField": {"name":"fieldA","type":"STRING"},
                    "operator": "EQUAL",
                    "value": "test1"
                },
                "constraintId2":{
                    "id": "constraintId2",
                    "contractId": "$contractId",
                    "contractField": {"name":"fieldB","type":"INTEGER"},
                    "operator": "GREATER_THAN",
                    "value": "500"
                }
            }'::jsonb,
            '[
                {
                    "constraintId": "constraintId",
                    "nestedRules": null,
                    "operation": "AND"
                },
                {
                    "constraintId": null,
                    "nestedRules": [
                        {
                            "constraintId": "constraintId",
                            "nestedRules": null,
                            "operation": "OR"
                        },
                        {
                            "constraintId": "constraintId2",
                            "nestedRules": null,
                            "operation": "AND"
                        }
                    ],
                    "operation": "AND"
                }
            ]'::jsonb)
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
            constraintFields = setOf(
                SegmentConstraint(
                    "constraintId",
                    contractId.toString(),
                    ContractField("fieldA", ContractFieldType.STRING),
                    SegmentConstraintOperator.EQUAL,
                    value = "test1",
                ),
                SegmentConstraint(
                    "constraintId2",
                    contractId.toString(),
                    ContractField("fieldB", ContractFieldType.INTEGER),
                    SegmentConstraintOperator.GREATER_THAN,
                    value = "500",
                ),
            ),
            constraintRules = listOf(
                ConstraintRule("constraintId", operation = ConstraintRuleOperation.AND),
                ConstraintRule(
                    nestedRules = listOf(
                        ConstraintRule("constraintId", operation = ConstraintRuleOperation.OR),
                        ConstraintRule("constraintId2", operation = ConstraintRuleOperation.AND),
                    ),
                    operation = ConstraintRuleOperation.AND,
                ),
            )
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
            INSERT INTO segments.segments_list_rm (segment_id, name, description, grouping_keys, constraint_fields, constraint_rules)
            VALUES ('$segmentId', 'segment name 1', 'segment description 1', '[
                {"name":"fieldE","type":"STRING"}
            ]'::jsonb,
            '{
                "constraintId":{
                    "id": "constraintId",
                    "contractId": "$contractId",
                    "contractField": {"name":"fieldA","type":"STRING"},
                    "operator": "EQUAL",
                    "value": "test1"
                }
            }'::jsonb, '[]'::jsonb),
            ('$segmentId2', 'segment name 2', 'segment description 2', '[
                {"name":"fieldE","type":"STRING"}
            ]'::jsonb,
            '{
                "constraintId2":{
                    "id": "constraintId2",
                    "contractId": "$contractId",
                    "contractField": {"name":"fieldC","type":"STRING"},
                    "operator": "EQUAL",
                    "value": "test1"
                }
            }'::jsonb, '[]'::jsonb)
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
                constraintFields = setOf(
                    SegmentConstraint(
                        "constraintId",
                        contractId.toString(),
                        ContractField("fieldA", ContractFieldType.STRING),
                        SegmentConstraintOperator.EQUAL,
                        value = "test1",
                    ),
                ),
                constraintRules = emptyList(),
            ),
            Segment(
                segmentId2,
                "segment name 2",
                "segment description 2",
                groupingKeys = listOf(
                    SegmentGroupingKey(ContractField("fieldE", ContractFieldType.STRING)),
                ),
                constraintFields = setOf(
                    SegmentConstraint(
                        "constraintId2",
                        contractId.toString(),
                        ContractField("fieldC", ContractFieldType.STRING),
                        SegmentConstraintOperator.EQUAL,
                        value = "test1",
                    ),
                ),
                constraintRules = emptyList(),
            ),
        )

        assertEquals(expected, actual)
    }

}
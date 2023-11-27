package com.siliconatom.achilles.segment.postgresreadmodel

import com.siliconatom.achilles.contract.domain.Contract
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
            INSERT INTO segments.segments_list_rm (segment_id, name, description, grouping_keys, constraint_fields)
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
            constraintFields = setOf(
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
            )
        )

        assertEquals(expected, actual)
    }

}
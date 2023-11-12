package com.siliconatom.achilles.segment.domain

import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.contract.domain.ContractFieldType
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.ValueSource
import java.util.*
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SegmentConfigurationTest {

    private val segmentId = UUID.randomUUID()
    private val contractId = UUID.randomUUID().toString()
    private lateinit var segment: SegmentConfiguration

    @BeforeEach
    fun setup() {
        segment = SegmentConfiguration(segmentId.toString())
        segment.create(CreateSegmentCommand("name", "description"))
        segment.setGroupingKey(SetSegmentGroupingKeysCommand(segmentId, listOf(SegmentGroupingKey("contractId", ContractField("fieldA", ContractFieldType.STRING)))))
    }

    @Test
    fun `given segment does not contain contract constraint, when event payload provided, then return empty map`() {
        val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.STRING), SegmentConstraintOperator.EQUAL, "valueA")
        segment.addConstraint(constraint)

        val mappedFields = segment.contractFieldMatchesSegmentConstraints("anotherContract", mapOf(Pair("fieldB", "something")))

        assertTrue(mappedFields.isEmpty())
    }

    @Test
    fun `given segment contains contract id but not the required field, when event payload provided, then return empty map`() {
        val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.STRING), SegmentConstraintOperator.EQUAL, "valueA")
        segment.addConstraint(constraint)

        val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldC", "something")))

        assertTrue(mappedFields.isEmpty())
    }

    @Nested
    inner class StringTests {

        @ParameterizedTest
        @EnumSource(SegmentConstraintOperator::class, mode = EnumSource.Mode.EXCLUDE, names = ["EQUAL", "NOT_EQUAL"])
        fun `given unsupported operator, when operator provided, then throw IllegalArgumentException`(operator: SegmentConstraintOperator) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.STRING), operator, "valueA")
            segment.addConstraint(constraint)

            val e = assertThrows<IllegalArgumentException> { segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", "valueB"))) }
        }

        @Test
        fun `given segment contains constraint string field with equals operator, when field does not equal, then return empty map`() {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.STRING), SegmentConstraintOperator.EQUAL, "valueA")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", "valueB")))

            assertEquals(emptyMap(), mappedFields)
        }

        @Test
        fun `given segment contains constraint string field with equals operator, when field does equal, then return field in map`() {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.STRING), SegmentConstraintOperator.EQUAL, "valueA")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", "valueA")))

            assertEquals(mapOf(Pair("fieldA", "valueA")), mappedFields)
        }

        @Test
        fun `given segment contains constraint string field with not equals operator, when field does not equal, then return field in map`() {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.STRING), SegmentConstraintOperator.NOT_EQUAL, "valueA")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", "valueB")))

            assertEquals(mapOf(Pair("fieldA", "valueB")), mappedFields)
        }

        @Test
        fun `given segment contains constraint string field with not equals operator, when field does equal, then return empty map`() {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.STRING), SegmentConstraintOperator.NOT_EQUAL, "valueA")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", "valueA")))

            assertEquals(emptyMap(), mappedFields)
        }
    }

    @Nested
    inner class IntegerTests {
        @ParameterizedTest
        @ValueSource(longs = [-10, 0, 11])
        fun `given segment contains constraint int field with equals operator, when field does not equal, then return empty map`(valueA: Long) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.EQUAL, "10")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(emptyMap(), mappedFields)
        }

        @Test
        fun `given segment contains constraint int field with equals operator, when field does equal, then return field in map`() {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.EQUAL, "10")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", 10L)))

            assertEquals(mapOf(Pair("fieldA", 10L)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [-10, 0, 11])
        fun `given segment contains constraint int field with not equals operator, when field does not equal, then return field in map`(valueA: Long) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.NOT_EQUAL, "10")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(mapOf(Pair("fieldA", valueA)), mappedFields)
        }

        @Test
        fun `given segment contains constraint int field with not equals operator, when field does equal, then return empty map`() {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.NOT_EQUAL, "10")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", 10L)))

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [11, 15, 20])
        fun `given segment contains constraint int field with greater than operator, when field is greater than value, then return field in map`(valueA: Long) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.GREATER_THAN, "10")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(mapOf(Pair("fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [-10, 0, 5, 10])
        fun `given segment contains constraint int field with greater than operator, when field is less than or equal to value, then return empty map`(valueA: Long) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.GREATER_THAN, "10")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [-10, 0, 5])
        fun `given segment contains constraint int field with less than operator, when field is less than value, then return field in map`(valueA: Long) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.LESS_THAN, "10")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(mapOf(Pair("fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [10, 11, 15, 20])
        fun `given segment contains constraint int field with less than operator, when field is greater than or equal to value, then return empty map`(valueA: Long) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.LESS_THAN, "10")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [10, 11, 15, 20])
        fun `given segment contains constraint int field with greater than or equal operator, when field is greater than or equal to value, then return field in map`(valueA: Long) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.GREATER_THAN_OR_EQUAL, "10")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(mapOf(Pair("fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [-10, 0, 9])
        fun `given segment contains constraint int field with greater than or equal operator, when field is less than value, then return empty map`(valueA: Long) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.GREATER_THAN_OR_EQUAL, "10")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [-10, 0, 5, 10])
        fun `given segment contains constraint int field with less than or equal operator, when field is less than or equal to value, then return field in map`(valueA: Long) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.LESS_THAN_OR_EQUAL, "10")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(mapOf(Pair("fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [11, 15, 20])
        fun `given segment contains constraint int field with less than or equal operator, when field is more than value, then return empty map`(valueA: Long) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.LESS_THAN_OR_EQUAL, "10")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(emptyMap(), mappedFields)
        }
    }

    @Nested
    inner class DecimalTests {
        @ParameterizedTest
        @ValueSource(doubles = [-10.2, 0.0, 10.0, 10.1, 10.25, 10.3, 15.0])
        fun `given segment contains constraint decimal field with equals operator, when field does not equal, then return empty map`(valueA: Double) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.EQUAL, "10.2")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [10.2, 10.20, 10.2000005, 10.200001])
        fun `given segment contains constraint decimal field with equals operator, when field does equal, then return field in map`(valueA: Double) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.EQUAL, "10.2")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(mapOf(Pair("fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [-10.2, 0.0, 10.0, 10.1, 10.25, 10.3, 15.0])
        fun `given segment contains constraint decimal field with not equals operator, when field does not equal, then return field in map`(valueA: Double) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.NOT_EQUAL, "10.2")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(mapOf(Pair("fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [10.2, 10.20, 10.2000005, 10.200001])
        fun `given segment contains constraint decimal field with not equals operator, when field does equal, then return empty map`(valueA: Double) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.NOT_EQUAL, "10.2")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [10.25, 10.3, 15.0])
        fun `given segment contains constraint decimal field with greater than operator, when field is greater than value, then return field in map`(valueA: Double) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.GREATER_THAN, "10.2")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(mapOf(Pair("fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [-10.0, 0.0, 5.0, 10.0, 10.1, 10.2])
        fun `given segment contains constraint decimal field with greater than operator, when field is less than or equal to value, then return empty map`(valueA: Double) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.GREATER_THAN, "10.2")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [-10.0, 0.0, 5.0, 10.1, 10.19])
        fun `given segment contains constraint decimal field with less than operator, when field is less than value, then return field in map`(valueA: Double) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.LESS_THAN, "10.2")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(mapOf(Pair("fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [10.2, 10.25, 15.0, 20.0])
        fun `given segment contains constraint decimal field with less than operator, when field is greater than or equal to value, then return empty map`(valueA: Double) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.LESS_THAN, "10.2")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [10.2, 10.25, 15.0, 20.0])
        fun `given segment contains constraint decimal field with greater than or equal operator, when field is greater than or equal to value, then return field in map`(valueA: Double) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.GREATER_THAN_OR_EQUAL, "10.2")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(mapOf(Pair("fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [-10.0, 0.0, 5.0, 10.1, 10.19])
        fun `given segment contains constraint decimal field with greater than or equal operator, when field is less than value, then return empty map`(valueA: Double) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.GREATER_THAN_OR_EQUAL, "10.2")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [-10.0, 0.0, 5.0, 10.1, 10.19, 10.2])
        fun `given segment contains constraint decimal field with less than or equal operator, when field is less than or equal to value, then return field in map`(valueA: Double) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.LESS_THAN_OR_EQUAL, "10.2")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(mapOf(Pair("fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [10.20005, 10.21, 10.25, 15.0, 20.0])
        fun `given segment contains constraint decimal field with less than or equal operator, when field is more than value, then return empty map`(valueA: Double) {
            val constraint = SegmentConstraint(contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.LESS_THAN_OR_EQUAL, "10.2")
            segment.addConstraint(constraint)

            val mappedFields = segment.contractFieldMatchesSegmentConstraints(contractId, mapOf(Pair("fieldA", valueA)))

            assertEquals(emptyMap(), mappedFields)
        }
    }

}
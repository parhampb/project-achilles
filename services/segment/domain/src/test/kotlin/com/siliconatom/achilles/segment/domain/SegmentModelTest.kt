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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SegmentTest {

    private val segmentId = UUID.randomUUID()
    private val contractId = UUID.randomUUID().toString()
    private val constraintId = UUID.randomUUID().toString()

    private lateinit var segment: Segment

    @BeforeEach
    fun setup() {
        segment = Segment(
            segmentId,
            "segment name",
            "segment description",
            listOf(SegmentGroupingKey(ContractField("fieldA", ContractFieldType.STRING))),
            constraintFields = emptySet(),
            constraintRules = emptyList(),
        )
    }

    @Test
    fun `given segment does not contain contract constraint, when event payload provided, then return empty map`() {
        val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.STRING), SegmentConstraintOperator.EQUAL, "valueA")
        addSegmentConstraint(constraint)

        val constraintValuesResult = segment.extractConstraintValuesFromEvent("anotherContract", event = mapOf(Pair("fieldB", "something")), currentState = emptyMap())

        val mappedFields = constraintValuesResult.approvedFields

        assertTrue(mappedFields.isEmpty())
    }

    @Test
    fun `given segment contains contract id but not the required field, when event payload provided, then return empty map`() {
        val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.STRING), SegmentConstraintOperator.EQUAL, "valueA")
        addSegmentConstraint(constraint)

        val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldC", "something")), currentState = emptyMap())

        val mappedFields = constraintValuesResult.approvedFields

        assertTrue(mappedFields.isEmpty())
    }

    @Nested
    inner class StringTests {

        @ParameterizedTest
        @EnumSource(SegmentConstraintOperator::class, mode = EnumSource.Mode.EXCLUDE, names = ["EQUAL", "NOT_EQUAL"])
        fun `given unsupported operator, when operator provided, then throw IllegalArgumentException`(operator: SegmentConstraintOperator) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.STRING), operator, "valueA")
            addSegmentConstraint(constraint)

            val e = assertThrows<IllegalArgumentException> { segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", "valueB")), currentState = emptyMap()) }
        }

        @Test
        fun `given segment contains constraint string field with equals operator, when field does not equal, then return empty map`() {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.STRING), SegmentConstraintOperator.EQUAL, "valueA")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", "valueB")), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(emptyMap(), mappedFields)
        }

        @Test
        fun `given segment contains constraint string field with equals operator, when field does equal, then return field in map`() {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.STRING), SegmentConstraintOperator.EQUAL, "valueA")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", "valueA")), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", "valueA")), mappedFields)
        }

        @Test
        fun `given segment contains constraint string field with not equals operator, when field does not equal, then return field in map`() {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.STRING), SegmentConstraintOperator.NOT_EQUAL, "valueA")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", "valueB")), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", "valueB")), mappedFields)
        }

        @Test
        fun `given segment contains constraint string field with not equals operator, when field does equal, then return empty map`() {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.STRING), SegmentConstraintOperator.NOT_EQUAL, "valueA")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", "valueA")), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(emptyMap(), mappedFields)
        }
    }

    @Nested
    inner class IntegerTests {
        @ParameterizedTest
        @ValueSource(longs = [-10, 0, 11])
        fun `given segment contains constraint int field with equals operator, when field does not equal, then return empty map`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.EQUAL, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(emptyMap(), mappedFields)
        }

        @Test
        fun `given segment contains constraint int field with equals operator, when field does equal, then return field in map`() {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.EQUAL, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", 10L)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", 10L)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [-10, 0, 11])
        fun `given segment contains constraint int field with not equals operator, when field does not equal, then return field in map`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.NOT_EQUAL, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA)), mappedFields)
        }

        @Test
        fun `given segment contains constraint int field with not equals operator, when field does equal, then return empty map`() {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.NOT_EQUAL, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", 10L)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [11, 15, 20])
        fun `given segment contains constraint int field with greater than operator, when field is greater than value, then return field in map`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.GREATER_THAN, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [-10, 0, 5, 10])
        fun `given segment contains constraint int field with greater than operator, when field is less than or equal to value, then return empty map`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.GREATER_THAN, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [-10, 0, 5])
        fun `given segment contains constraint int field with less than operator, when field is less than value, then return field in map`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.LESS_THAN, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [10, 11, 15, 20])
        fun `given segment contains constraint int field with less than operator, when field is greater than or equal to value, then return empty map`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.LESS_THAN, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [10, 11, 15, 20])
        fun `given segment contains constraint int field with greater than or equal operator, when field is greater than or equal to value, then return field in map`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.GREATER_THAN_OR_EQUAL, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [-10, 0, 9])
        fun `given segment contains constraint int field with greater than or equal operator, when field is less than value, then return empty map`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.GREATER_THAN_OR_EQUAL, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [-10, 0, 5, 10])
        fun `given segment contains constraint int field with less than or equal operator, when field is less than or equal to value, then return field in map`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.LESS_THAN_OR_EQUAL, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [11, 15, 20])
        fun `given segment contains constraint int field with less than or equal operator, when field is more than value, then return empty map`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.LESS_THAN_OR_EQUAL, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [6, 7, 8, 9])
        fun `given segment contains constraint int field with sum greater than operator, when field + current state is greater than value, then return field in map and progressed state field`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.SUM_GREATER_THAN, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = mapOf(Pair("$constraintId.fieldA", 5L)))

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA + 5L)), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA + 5L)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.ENTERED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [2, 3, 4, 5])
        fun `given segment contains constraint int field with sum greater than operator, when field + current state is less than or equal to value, then return empty map and progressed state field`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.SUM_GREATER_THAN, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = mapOf(Pair("$constraintId.fieldA", 5L)))

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(emptyMap(), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", 5L + valueA)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.UNCHANGED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [5, 6, 7, 8, 9])
        fun `given segment contains constraint int field with sum greater than or equal operator, when field + current state is greater than or equal to value, then return field in map and progressed state field`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.SUM_GREATER_THAN_OR_EQUAL, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = mapOf(Pair("$constraintId.fieldA", 5L)))

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA + 5L)), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA + 5L)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.ENTERED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [-10, 0, 4])
        fun `given segment contains constraint int field with sum greater than or equal operator, when field + current state is less than value, then return empty map and progressed state field`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.SUM_GREATER_THAN_OR_EQUAL, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = mapOf(Pair("$constraintId.fieldA", 5L)))

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(emptyMap(), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", 5L + valueA)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.UNCHANGED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [-10, 0, 4])
        fun `given segment contains constraint int field with sum less than operator, when field + current state is greater than value, then return empty map and progressed state field`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.SUM_LESS_THAN, "-15")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = mapOf(Pair("$constraintId.fieldA", -4L)))

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(emptyMap(), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", -4L + valueA)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.UNCHANGED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [-10, 0, 4])
        fun `given segment contains constraint int field with sum less than operator, when field + current state is less than value, then return result in map and progressed state field`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.SUM_LESS_THAN, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = mapOf(Pair("$constraintId.fieldA", 5L)))

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", 5L + valueA)), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", 5L + valueA)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.UNCHANGED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [-10, 0, 4])
        fun `given segment contains constraint int field with sum less than operator, when field with no state current state is less than value, then return result in map and progressed state field and ENTERED status`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.SUM_LESS_THAN, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA)), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.ENTERED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [5, 6, 7, 10])
        fun `given segment contains constraint int field with sum less than operator, when field + current state is more than or equal to value, then return empty result map and progressed state field with an Exited state`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.SUM_LESS_THAN, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = mapOf(Pair("$constraintId.fieldA", 5L)))

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(emptyMap(), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", 5L + valueA)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.EXITED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [-10, 0, 5])
        fun `given segment contains constraint int field with sum less than or equal operator, when field + current state is less than or equal to value, then return result in map and progressed state field`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.SUM_LESS_THAN_OR_EQUAL, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = mapOf(Pair("$constraintId.fieldA", 5L)))

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", 5L + valueA)), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", 5L + valueA)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.UNCHANGED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [-10, 0, 4, 10])
        fun `given segment contains constraint int field with sum less than or equal operator, when field with no state current state is less than or equal to value, then return result in map and progressed state field and ENTERED status`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.SUM_LESS_THAN_OR_EQUAL, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA)), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.ENTERED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(longs = [6, 7, 10])
        fun `given segment contains constraint int field with sum less than or equal operator, when field + current state is more than value, then return empty result map and progressed state field with an Exited state`(valueA: Long) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.INTEGER), SegmentConstraintOperator.SUM_LESS_THAN_OR_EQUAL, "10")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = mapOf(Pair("$constraintId.fieldA", 5L)))

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(emptyMap(), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", 5L + valueA)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.EXITED)), constraintValuesResult.stateDeltaFields)
        }
    }

    @Nested
    inner class DecimalTests {
        @ParameterizedTest
        @ValueSource(doubles = [-10.2, 0.0, 10.0, 10.1, 10.25, 10.3, 15.0])
        fun `given segment contains constraint decimal field with equals operator, when field does not equal, then return empty map`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.EQUAL, "10.2")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [10.2, 10.20, 10.2000005, 10.200001])
        fun `given segment contains constraint decimal field with equals operator, when field does equal, then return field in map`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.EQUAL, "10.2")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [-10.2, 0.0, 10.0, 10.1, 10.25, 10.3, 15.0])
        fun `given segment contains constraint decimal field with not equals operator, when field does not equal, then return field in map`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.NOT_EQUAL, "10.2")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [10.2, 10.20, 10.2000005, 10.200001])
        fun `given segment contains constraint decimal field with not equals operator, when field does equal, then return empty map`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.NOT_EQUAL, "10.2")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [10.25, 10.3, 15.0])
        fun `given segment contains constraint decimal field with greater than operator, when field is greater than value, then return field in map`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.GREATER_THAN, "10.2")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [-10.0, 0.0, 5.0, 10.0, 10.1, 10.2])
        fun `given segment contains constraint decimal field with greater than operator, when field is less than or equal to value, then return empty map`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.GREATER_THAN, "10.2")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [-10.0, 0.0, 5.0, 10.1, 10.19])
        fun `given segment contains constraint decimal field with less than operator, when field is less than value, then return field in map`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.LESS_THAN, "10.2")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [10.2, 10.25, 15.0, 20.0])
        fun `given segment contains constraint decimal field with less than operator, when field is greater than or equal to value, then return empty map`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.LESS_THAN, "10.2")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [10.2, 10.25, 15.0, 20.0])
        fun `given segment contains constraint decimal field with greater than or equal operator, when field is greater than or equal to value, then return field in map`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.GREATER_THAN_OR_EQUAL, "10.2")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [-10.0, 0.0, 5.0, 10.1, 10.19])
        fun `given segment contains constraint decimal field with greater than or equal operator, when field is less than value, then return empty map`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.GREATER_THAN_OR_EQUAL, "10.2")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [-10.0, 0.0, 5.0, 10.1, 10.19, 10.2])
        fun `given segment contains constraint decimal field with less than or equal operator, when field is less than or equal to value, then return field in map`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.LESS_THAN_OR_EQUAL, "10.2")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA)), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [10.20005, 10.21, 10.25, 15.0, 20.0])
        fun `given segment contains constraint decimal field with less than or equal operator, when field is more than value, then return empty map`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.LESS_THAN_OR_EQUAL, "10.2")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(emptyMap(), mappedFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [4.7, 6.25, 7.3, 9.0])
        fun `given segment contains constraint decimal field with sum greater than operator, when field + current state is greater than value, then return field in map and progressed state field`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.SUM_GREATER_THAN, "10.2")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = mapOf(Pair("$constraintId.fieldA", 5.6)))

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA + 5.6)), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA + 5.6)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.ENTERED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [-10.0, 0.0, 3.0, 4.0, 4.1, 4.2])
        fun `given segment contains constraint decimal field with sum greater than operator, when field + current state is less than or equal to value, then return empty map`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.SUM_GREATER_THAN, "10.2")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = mapOf(Pair("$constraintId.fieldA", 6.0)))

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(emptyMap(), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", 6.0 + valueA)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.UNCHANGED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [4.6, 4.7, 6.25, 7.3, 9.0])
        fun `given segment contains constraint decimal field with sum greater than or equal operator, when field + current state is greater than or equal value, then return field in map and progressed state field`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.SUM_GREATER_THAN_OR_EQUAL, "10.2")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = mapOf(Pair("$constraintId.fieldA", 5.6)))

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA + 5.6)), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA + 5.6)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.ENTERED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [-10.0, 0.0, 3.0, 4.0, 4.1])
        fun `given segment contains constraint decimal field with sum greater than or equal operator, when field + current state is less than to value, then return empty map`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.SUM_GREATER_THAN_OR_EQUAL, "10.2")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = mapOf(Pair("$constraintId.fieldA", 6.0)))

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(emptyMap(), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", 6.0 + valueA)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.UNCHANGED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [-10.0, 0.0, 4.0])
        fun `given segment contains constraint decimal field with sum less than operator, when field + current state is greater than value, then return empty map and progressed state field`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.SUM_LESS_THAN, "-15.0")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = mapOf(Pair("$constraintId.fieldA", -4.0)))

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(emptyMap(), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", -4.0 + valueA)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.UNCHANGED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [-10.0, 0.0, 4.0])
        fun `given segment contains constraint decimal field with sum less than operator, when field + current state is less than value, then return result in map and progressed state field`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.SUM_LESS_THAN, "10.0")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = mapOf(Pair("$constraintId.fieldA", 5.0)))

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", 5.0 + valueA)), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", 5.0 + valueA)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.UNCHANGED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [-10.0, 0.0, 4.0])
        fun `given segment contains constraint decimal field with sum less than operator, when field with no state current state is less than value, then return result in map and progressed state field and ENTERED status`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.SUM_LESS_THAN, "10.0")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA)), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.ENTERED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [5.0, 6.0, 7.0, 10.0])
        fun `given segment contains constraint decimal field with sum less than operator, when field + current state is more than or equal to value, then return empty result map and progressed state field with an Exited state`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.SUM_LESS_THAN, "10.0")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = mapOf(Pair("$constraintId.fieldA", 5.0)))

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(emptyMap(), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", 5.0 + valueA)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.EXITED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [-10.0, 0.0, 5.0])
        fun `given segment contains constraint decimal field with sum less than or equal operator, when field + current state is less than or equal to value, then return result in map and progressed state field`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.SUM_LESS_THAN_OR_EQUAL, "10.0")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = mapOf(Pair("$constraintId.fieldA", 5.0)))

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", 5.0 + valueA)), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", 5.0 + valueA)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.UNCHANGED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [-10.0, 0.0, 4.0, 10.0])
        fun `given segment contains constraint decimal field with sum less than or equal operator, when field with no state current state is less than or equal to value, then return result in map and progressed state field and ENTERED status`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.SUM_LESS_THAN_OR_EQUAL, "10.0")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA)), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", valueA)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.ENTERED)), constraintValuesResult.stateDeltaFields)
        }

        @ParameterizedTest
        @ValueSource(doubles = [6.0, 7.0, 10.0])
        fun `given segment contains constraint decimal field with sum less than or equal operator, when field + current state is more than value, then return empty result map and progressed state field with an Exited state`(valueA: Double) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.DECIMAL), SegmentConstraintOperator.SUM_LESS_THAN_OR_EQUAL, "10.0")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", valueA)), currentState = mapOf(Pair("$constraintId.fieldA", 5.0)))

            val mappedFields = constraintValuesResult.approvedFields
            val progressedStateFields = constraintValuesResult.stateProgressedFields

            assertEquals(emptyMap(), mappedFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", 5.0 + valueA)), progressedStateFields)
            assertEquals(mapOf(Pair("$constraintId.fieldA", PassConstraintResultStateDelta.EXITED)), constraintValuesResult.stateDeltaFields)
        }
    }

    @Nested
    inner class BooleanTests {

        @ParameterizedTest
        @EnumSource(SegmentConstraintOperator::class, mode = EnumSource.Mode.EXCLUDE, names = ["EQUAL", "NOT_EQUAL"])
        fun `given unsupported operator, when operator provided, then throw IllegalArgumentException`(operator: SegmentConstraintOperator) {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.BOOLEAN), operator, "true")
            addSegmentConstraint(constraint)

            val e = assertThrows<IllegalArgumentException> { segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", true)), currentState = emptyMap()) }
        }

        @Test
        fun `given segment contains constraint boolean field with equals operator, when field does not equal, then return empty map`() {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.BOOLEAN), SegmentConstraintOperator.EQUAL, "true")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", false)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(emptyMap(), mappedFields)
        }

        @Test
        fun `given segment contains constraint boolean field with equals operator, when field does equal, then return field in map`() {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.BOOLEAN), SegmentConstraintOperator.EQUAL, "true")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", true)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", true)), mappedFields)
        }

        @Test
        fun `given segment contains constraint string field with not equals operator, when field does not equal, then return field in map`() {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.BOOLEAN), SegmentConstraintOperator.NOT_EQUAL, "true")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", false)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(mapOf(Pair("$constraintId.fieldA", false)), mappedFields)
        }

        @Test
        fun `given segment contains constraint string field with not equals operator, when field does equal, then return empty map`() {
            val constraint = SegmentConstraint(constraintId, contractId, ContractField("fieldA", ContractFieldType.BOOLEAN), SegmentConstraintOperator.NOT_EQUAL, "true")
            addSegmentConstraint(constraint)

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(contractId, event = mapOf(Pair("fieldA", true)), currentState = emptyMap())

            val mappedFields = constraintValuesResult.approvedFields

            assertEquals(emptyMap(), mappedFields)
        }
    }
    
    private fun addSegmentConstraint(constraint: SegmentConstraint) {
        segment = segment.copy(
            constraintFields = setOf(
                *segment.constraintFields.toTypedArray(),
                constraint,
            )
        )
    }

}

class ConstraintRuleTest {

    @Test
    fun `given both empty constraintId and nestedRules, when creating ConstraintRule, then throw IllegalArgumentException`() {
        val e1 = assertThrows<IllegalArgumentException> { ConstraintRule(constraintId = null, nestedRules = null, ConstraintRuleOperation.AND) }
        assertEquals("one of constraintId or nestedRules must be set", e1.message)

        val e2 = assertThrows<IllegalArgumentException> { ConstraintRule(constraintId = "  ", nestedRules = emptyList(), ConstraintRuleOperation.AND) }
        assertEquals("one of constraintId or nestedRules must be set", e2.message)
    }

    @Test
    fun `given both non empty constraintId and nestedRules, when creating ConstraintRule, then throw IllegalArgumentException`() {
        val nestedConstraints = listOf(
            ConstraintRule(
                constraintId = "another_constraint",
                nestedRules = null,
                ConstraintRuleOperation.AND,
            )
        )
        val e = assertThrows<IllegalArgumentException> { ConstraintRule(constraintId = "myConstraint", nestedConstraints, ConstraintRuleOperation.AND) }
        assertEquals("both constraintId[myConstraint] and nestedRules[$nestedConstraints] cannot be set together", e.message)
    }

    @Test
    fun `given rule with just constraintId, when getAllConstraintIds, then return a set with 1 item`() {
        val constraint = ConstraintRule(
            constraintId = "constraint",
            nestedRules = null,
            ConstraintRuleOperation.AND,
        )

        val expected = setOf("constraint")
        assertEquals(expected, constraint.getAllConstraintIds())
    }

    @Test
    fun `given constraint rule with nestedRules, when getAllConstraintIds, then return set with all constraint ids`() {
        val constraint = ConstraintRule(
            constraintId = null,
            nestedRules = listOf(
                ConstraintRule(
                    constraintId = "constraintId1",
                    operation = ConstraintRuleOperation.AND
                ),
                ConstraintRule(
                    constraintId = "constraintId2",
                    operation = ConstraintRuleOperation.AND
                ),
            ),
            operation = ConstraintRuleOperation.AND,
        )

        val expected = setOf("constraintId1", "constraintId2")
        assertEquals(expected, constraint.getAllConstraintIds())
    }

    @Test
    fun `given constraint rule with nestedRules, when getAllConstraintIds with multiple same constraint ids, then return set with unique constraint ids`() {
        val constraint = ConstraintRule(
            nestedRules = listOf(
                ConstraintRule(
                    constraintId = "constraintId1",
                    operation = ConstraintRuleOperation.AND
                ),
                ConstraintRule(
                    nestedRules = listOf(
                        ConstraintRule(
                            constraintId = "constraintId1",
                            operation = ConstraintRuleOperation.AND
                        ),
                        ConstraintRule(
                            constraintId = "constraintId2",
                            operation = ConstraintRuleOperation.AND
                        ),
                        ConstraintRule(
                            constraintId = "constraintId3",
                            operation = ConstraintRuleOperation.AND
                        ),
                    ),
                    operation = ConstraintRuleOperation.AND
                ),
            ),
            operation = ConstraintRuleOperation.AND,
        )

        val expected = setOf("constraintId1", "constraintId2", "constraintId3")
        assertEquals(expected, constraint.getAllConstraintIds())
    }

    @Test
    fun `given constraint rule with single constraint, when satisfiesRule called with set of inputs not including constraint, then return false`() {
        val constraint = ConstraintRule(
            constraintId = "constraintId1",
            nestedRules = null,
            ConstraintRuleOperation.AND,
        )

        val inputFields = setOf("constraintId2")

        assertFalse(constraint.satisfiesRule(inputFields))
    }

    @Test
    fun `given constraint rule with single constraint, when satisfiesRule called with set of inputs including constraint, then return true`() {
        val constraint = ConstraintRule(
            constraintId = "constraintId1",
            nestedRules = null,
            ConstraintRuleOperation.AND,
        )

        val inputFields = setOf("constraintId1")

        assertTrue(constraint.satisfiesRule(inputFields))
    }

    @Test
    fun `given constraint rule with nested rules, when satisfiesRule called with set of inputs not including any constraints with all AND operators, then return false`() {
        val constraint = ConstraintRule(
            constraintId = null,
            nestedRules = listOf(
                ConstraintRule(
                    constraintId = "constraintId1",
                    operation = ConstraintRuleOperation.AND
                ),
                ConstraintRule(
                    constraintId = "constraintId2",
                    operation = ConstraintRuleOperation.AND
                ),
            ),
            operation = ConstraintRuleOperation.AND,
        )

        val inputFields = emptySet<String>()

        assertFalse(constraint.satisfiesRule(inputFields))
    }

    @ParameterizedTest
    @ValueSource(strings = ["constraintId1", "constraintId2"])
    fun `given constraint rule with nested rules, when satisfiesRule called with set of inputs including some constraints with all AND operators, then return false`(inputValue: String) {
        val constraint = ConstraintRule(
            constraintId = null,
            nestedRules = listOf(
                ConstraintRule(
                    constraintId = "constraintId1",
                    operation = ConstraintRuleOperation.AND
                ),
                ConstraintRule(
                    constraintId = "constraintId2",
                    operation = ConstraintRuleOperation.AND
                ),
            ),
            operation = ConstraintRuleOperation.AND,
        )

        val inputFields = setOf(inputValue)

        assertFalse(constraint.satisfiesRule(inputFields))
    }

    @Test
    fun `given constraint rule with nested rules, when satisfiesRule called with set of inputs not including any constraints with all OR operators, then return false`() {
        val constraint = ConstraintRule(
            constraintId = null,
            nestedRules = listOf(
                ConstraintRule(
                    constraintId = "constraintId1",
                    operation = ConstraintRuleOperation.OR
                ),
                ConstraintRule(
                    constraintId = "constraintId2",
                    operation = ConstraintRuleOperation.OR
                ),
            ),
            operation = ConstraintRuleOperation.AND,
        )

        val inputFields = emptySet<String>()

        assertFalse(constraint.satisfiesRule(inputFields))
    }

    @Test
    fun `given constraint rule with nested rules, when satisfiesRule called with set of inputs including all constraints with all AND operators, then return true`() {
        val constraint = ConstraintRule(
            constraintId = null,
            nestedRules = listOf(
                ConstraintRule(
                    constraintId = "constraintId1",
                    operation = ConstraintRuleOperation.AND
                ),
                ConstraintRule(
                    constraintId = "constraintId2",
                    operation = ConstraintRuleOperation.AND
                ),
            ),
            operation = ConstraintRuleOperation.AND,
        )

        val inputFields = setOf("constraintId1", "constraintId2")

        assertTrue(constraint.satisfiesRule(inputFields))
    }

    @Test
    fun `given constraint rule with nested rules, when satisfiesRule called with set of inputs including all constraints with all OR operators, then return true`() {
        val constraint = ConstraintRule(
            constraintId = null,
            nestedRules = listOf(
                ConstraintRule(
                    constraintId = "constraintId1",
                    operation = ConstraintRuleOperation.OR
                ),
                ConstraintRule(
                    constraintId = "constraintId2",
                    operation = ConstraintRuleOperation.OR
                ),
            ),
            operation = ConstraintRuleOperation.AND,
        )

        val inputFields = setOf("constraintId1", "constraintId2")

        assertTrue(constraint.satisfiesRule(inputFields))
    }

    @ParameterizedTest
    @ValueSource(strings = ["constraintId1", "constraintId2"])
    fun `given constraint rule with nested rules, when satisfiesRule called with set of inputs including some constraints with all OR operators, then return true`(inputValue: String) {
        val constraint = ConstraintRule(
            constraintId = null,
            nestedRules = listOf(
                ConstraintRule(
                    constraintId = "constraintId1",
                    operation = ConstraintRuleOperation.OR
                ),
                ConstraintRule(
                    constraintId = "constraintId2",
                    operation = ConstraintRuleOperation.OR
                ),
            ),
            operation = ConstraintRuleOperation.AND,
        )

        val inputFields = setOf(inputValue)

        assertTrue(constraint.satisfiesRule(inputFields))
    }

    @Test
    fun `given constraint rule with nested rules, when satisfiesRule called with set of inputs including some constraints with mix of AND and OR operators, then calculate in left to right priority and return false`() {
        val constraint = ConstraintRule(
            constraintId = null,
            nestedRules = listOf(
                ConstraintRule(
                    constraintId = "constraintId1",
                    operation = ConstraintRuleOperation.OR
                ),
                ConstraintRule(
                    constraintId = "constraintId2",
                    operation = ConstraintRuleOperation.AND
                ),
                ConstraintRule(
                    constraintId = "constraintId3",
                    operation = ConstraintRuleOperation.OR
                ),
            ),
            operation = ConstraintRuleOperation.AND,
        )

        val inputFields = setOf("constraintId1", "constraintId2")

        assertFalse(constraint.satisfiesRule(inputFields))
    }

    @Test
    fun `given constraint rule with nested rules, when satisfiesRule called with set of inputs including some constraints with mix of AND and OR operators, then calculate in left to right priority and return true`() {
        val constraint = ConstraintRule(
            constraintId = null,
            nestedRules = listOf(
                ConstraintRule(
                    constraintId = "constraintId1",
                    operation = ConstraintRuleOperation.OR
                ),
                ConstraintRule(
                    constraintId = "constraintId2",
                    operation = ConstraintRuleOperation.AND
                ),
                ConstraintRule(
                    constraintId = "constraintId3",
                    operation = ConstraintRuleOperation.OR
                ),
            ),
            operation = ConstraintRuleOperation.AND,
        )

        val inputFields = setOf("constraintId1", "constraintId3")

        assertTrue(constraint.satisfiesRule(inputFields))
    }

    @Test
    fun `given constraint rule with multiple nested rules, when satisfiesRule called with set of inputs including some constraints with mix of AND and OR operators, then calculate in left to right priority and return false`() {
        val constraint = ConstraintRule(
            constraintId = null,
            nestedRules = listOf(
                ConstraintRule(
                    constraintId = "constraintId1",
                    operation = ConstraintRuleOperation.OR
                ),
                ConstraintRule(
                    constraintId = "constraintId2",
                    operation = ConstraintRuleOperation.AND
                ),
                ConstraintRule(
                    nestedRules = listOf(
                        ConstraintRule(
                            constraintId = "constraintId3",
                            operation = ConstraintRuleOperation.OR
                        ),
                        ConstraintRule(
                            constraintId = "constraintId4",
                            operation = ConstraintRuleOperation.OR
                        ),
                    ),
                    operation = ConstraintRuleOperation.AND
                ),
            ),
            operation = ConstraintRuleOperation.AND,
        )

        val inputFields = setOf("constraintId1", "constraintId2")

        assertFalse(constraint.satisfiesRule(inputFields))
    }

    @Test
    fun `given constraint rule with multiple nested rules, when satisfiesRule called with set of inputs including some constraints with mix of AND and OR operators, then calculate in left to right priority and return true`() {
        val constraint = ConstraintRule(
            constraintId = null,
            nestedRules = listOf(
                ConstraintRule(
                    constraintId = "constraintId1",
                    operation = ConstraintRuleOperation.OR
                ),
                ConstraintRule(
                    constraintId = "constraintId2",
                    operation = ConstraintRuleOperation.AND
                ),
                ConstraintRule(
                    nestedRules = listOf(
                        ConstraintRule(
                            constraintId = "constraintId3",
                            operation = ConstraintRuleOperation.OR
                        ),
                        ConstraintRule(
                            constraintId = "constraintId4",
                            operation = ConstraintRuleOperation.OR
                        ),
                    ),
                    operation = ConstraintRuleOperation.AND
                ),
            ),
            operation = ConstraintRuleOperation.AND,
        )

        val inputFields = setOf("constraintId1", "constraintId3")

        assertTrue(constraint.satisfiesRule(inputFields))
    }

}

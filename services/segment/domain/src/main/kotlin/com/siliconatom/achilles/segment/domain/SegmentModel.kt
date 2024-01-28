package com.siliconatom.achilles.segment.domain

import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.contract.domain.ContractFieldType
import kotlinx.serialization.Serializable
import java.util.*
import kotlin.math.absoluteValue

enum class SegmentConstraintOperator {
    EQUAL,
    NOT_EQUAL,
    GREATER_THAN,
    LESS_THAN,
    GREATER_THAN_OR_EQUAL,
    LESS_THAN_OR_EQUAL,

    SUM_GREATER_THAN,
    SUM_GREATER_THAN_OR_EQUAL,
}

@Serializable
data class SegmentConstraint(
    val contractId: String,
    val contractField: ContractField,
    val operator: SegmentConstraintOperator,
    val value: String,
) {

    fun doesFieldPassConstraint(eventValue: Any?, currentValue: Any?): Boolean {
        if (eventValue == null) return false

        return when (contractField.type) {
            ContractFieldType.STRING -> doesFieldPassConstraintString(eventValue)
            ContractFieldType.INTEGER -> doesFieldPassConstraintInteger(eventValue, currentValue ?: 0L)
            ContractFieldType.DECIMAL -> doesFieldPassConstraintDecimal(eventValue)
            ContractFieldType.BOOLEAN -> doesFieldPassConstraintBoolean(eventValue)
        }
    }

    private fun doesFieldPassConstraintString(fieldValue: Any): Boolean {
        val stringFieldValue = fieldValue as String

        return when (operator) {
            SegmentConstraintOperator.EQUAL -> stringFieldValue == value
            SegmentConstraintOperator.NOT_EQUAL -> stringFieldValue != value
            else -> throw IllegalArgumentException()
        }
    }

    private fun doesFieldPassConstraintInteger(fieldValue: Any, currentValue: Any): Boolean {
        val intFieldValue = fieldValue as Long
        val currentIntValue = currentValue as Long
        val constraintValue = value.toLong()

        return when (operator) {
            SegmentConstraintOperator.EQUAL -> intFieldValue == constraintValue
            SegmentConstraintOperator.NOT_EQUAL -> intFieldValue != constraintValue
            SegmentConstraintOperator.GREATER_THAN -> intFieldValue > constraintValue
            SegmentConstraintOperator.LESS_THAN -> intFieldValue < constraintValue
            SegmentConstraintOperator.GREATER_THAN_OR_EQUAL -> intFieldValue >= constraintValue
            SegmentConstraintOperator.LESS_THAN_OR_EQUAL -> intFieldValue <= constraintValue

            SegmentConstraintOperator.SUM_GREATER_THAN -> intFieldValue + currentIntValue > constraintValue
            SegmentConstraintOperator.SUM_GREATER_THAN_OR_EQUAL -> intFieldValue + currentIntValue >= constraintValue
        }
    }

    private fun doesFieldPassConstraintDecimal(fieldValue: Any): Boolean {
        val floatingFieldValue = fieldValue as Double
        val constraintValue = value.toDouble()

        return when (operator) {
            SegmentConstraintOperator.EQUAL -> (floatingFieldValue - constraintValue).absoluteValue < 0.00001
            SegmentConstraintOperator.NOT_EQUAL -> (floatingFieldValue - constraintValue).absoluteValue > 0.00001
            SegmentConstraintOperator.GREATER_THAN -> floatingFieldValue > constraintValue
            SegmentConstraintOperator.LESS_THAN -> floatingFieldValue < constraintValue
            SegmentConstraintOperator.GREATER_THAN_OR_EQUAL -> floatingFieldValue >= constraintValue
            SegmentConstraintOperator.LESS_THAN_OR_EQUAL -> floatingFieldValue <= constraintValue
            else -> throw IllegalArgumentException()
        }
    }

    private fun doesFieldPassConstraintBoolean(fieldValue: Any): Boolean {
        val booleanFieldValue = fieldValue as Boolean

        return when (operator) {
            SegmentConstraintOperator.EQUAL -> booleanFieldValue == value.toBoolean()
            SegmentConstraintOperator.NOT_EQUAL -> booleanFieldValue != value.toBoolean()
            else -> throw IllegalArgumentException()
        }
    }

}

@Serializable
data class SegmentGroupingKey(
    val contractField: ContractField,
)

data class Segment(
    val id: UUID,
    val name: String,
    val description: String,
    val groupingKeys: List<SegmentGroupingKey>,
    val constraintFields: Set<SegmentConstraint>,
) {

    private val constraintFullyQualifiedNames = constraintFields.map {
        "${it.contractId}.${it.contractField.name}"
    }.toSet()

    fun isContractIdPartOfSegment(contractId: String): Boolean {
        return constraintFields.find { it.contractId == contractId } != null
    }

    fun isEventPartOfGroupingKeys(event: Map<String, Any?>): Boolean {
        val groupingKeyNames = groupingKeys.map { it.contractField.name }.toSet()
        return event.keys.containsAll(groupingKeyNames)
    }

    fun areConstraintsComplete(existingFields: Map<String, Any?>): Boolean {
        return existingFields.keys == constraintFullyQualifiedNames
    }

    fun extractGroupingValuesFromEvent(event: Map<String, Any?>): List<Any> {
        val groupingKeyNames = groupingKeys.map { it.contractField.name }
        if (!event.keys.containsAll(groupingKeyNames)) {
            throw IllegalArgumentException()
        }

        val groupingKeyValues = mutableListOf<Any>()

        groupingKeyNames.forEach { key ->
            groupingKeyValues.add(event[key]!!)
        }

        return groupingKeyValues
    }

    fun extractConstraintValuesFromEvent(contractId: String, event: Map<String, Any?>, currentState: Map<String, Any?>): SegmentConstraintFieldsResult {
        val segmentApprovedFields = mutableMapOf<String, Any?>()
        val constraintContractIds = constraintFields.filter { it.contractId == contractId }.toSet()

        if (constraintContractIds.isEmpty()) {
            return SegmentConstraintFieldsResult(
                approvedFields = emptyMap(),
                stateProgressedFields = emptyMap(),
            )
        }

        constraintContractIds.forEach { constraint ->
            val fieldValue = event[constraint.contractField.name]
            val currentFieldValue = currentState[constraint.contractField.name]
            if (constraint.doesFieldPassConstraint(fieldValue, currentFieldValue)) {
                segmentApprovedFields[constraint.contractField.name] = fieldValue
            }
        }

        return SegmentConstraintFieldsResult(
            segmentApprovedFields,
            emptyMap(),
        )
    }

}

data class SegmentConstraintFieldsResult(
    val approvedFields: Map<String, Any?>,
    val stateProgressedFields: Map<String, Any>,
)

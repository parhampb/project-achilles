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
    SUM_LESS_THAN,
    SUM_LESS_THAN_OR_EQUAL,
}

enum class PassConstraintResultStateDelta {
    UNCHANGED,
    ENTERED,
    EXITED,
}

internal data class PassConstraintResult(
    val fieldPassed: Boolean,
    val stateUpdate: Any?,
    val stateDelta: PassConstraintResultStateDelta,
)

@Serializable
data class SegmentConstraint(
    val id: String,
    val contractId: String,
    val contractField: ContractField,
    val operator: SegmentConstraintOperator,
    val value: String,
) {

    // TODO probably should move this to the segment class instead?
    internal fun doesFieldPassConstraint(eventValue: Any?, currentValue: Any?): PassConstraintResult {
        if (eventValue == null) return PassConstraintResult(fieldPassed = false, stateUpdate = null, stateDelta = PassConstraintResultStateDelta.UNCHANGED)

        return when (contractField.type) {
            ContractFieldType.STRING -> doesFieldPassConstraintString(eventValue)
            ContractFieldType.INTEGER -> doesFieldPassConstraintInteger(eventValue, currentValue)
            ContractFieldType.DECIMAL -> doesFieldPassConstraintDecimal(eventValue, currentValue)
            ContractFieldType.BOOLEAN -> doesFieldPassConstraintBoolean(eventValue)
        }
    }

    private fun doesFieldPassConstraintString(fieldValue: Any): PassConstraintResult {
        val stringFieldValue = fieldValue as String

        return when (operator) {
            SegmentConstraintOperator.EQUAL -> PassConstraintResult(fieldPassed = stringFieldValue == value, stateUpdate = null, stateDelta = PassConstraintResultStateDelta.UNCHANGED)
            SegmentConstraintOperator.NOT_EQUAL -> PassConstraintResult(fieldPassed = stringFieldValue != value, stateUpdate = null, stateDelta = PassConstraintResultStateDelta.UNCHANGED)
            else -> throw IllegalArgumentException()
        }
    }

    private fun doesFieldPassConstraintInteger(fieldValue: Any, currentValue: Any?): PassConstraintResult {
        val intFieldValue = fieldValue as Long
        val currentIntValue = (currentValue as Long?) ?: 0L
        val constraintValue = value.toLong()

        return when (operator) {
            SegmentConstraintOperator.EQUAL -> PassConstraintResult(fieldPassed = intFieldValue == constraintValue, stateUpdate = null, stateDelta = PassConstraintResultStateDelta.UNCHANGED)
            SegmentConstraintOperator.NOT_EQUAL -> PassConstraintResult(fieldPassed = intFieldValue != constraintValue, stateUpdate = null, stateDelta = PassConstraintResultStateDelta.UNCHANGED)
            SegmentConstraintOperator.GREATER_THAN -> PassConstraintResult(fieldPassed = intFieldValue > constraintValue, stateUpdate = null, stateDelta = PassConstraintResultStateDelta.UNCHANGED)
            SegmentConstraintOperator.LESS_THAN -> PassConstraintResult(fieldPassed = intFieldValue < constraintValue, stateUpdate = null, stateDelta = PassConstraintResultStateDelta.UNCHANGED)
            SegmentConstraintOperator.GREATER_THAN_OR_EQUAL -> PassConstraintResult(fieldPassed = intFieldValue >= constraintValue, stateUpdate = null, stateDelta = PassConstraintResultStateDelta.UNCHANGED)
            SegmentConstraintOperator.LESS_THAN_OR_EQUAL -> PassConstraintResult(fieldPassed = intFieldValue <= constraintValue, stateUpdate = null, stateDelta = PassConstraintResultStateDelta.UNCHANGED)

            SegmentConstraintOperator.SUM_GREATER_THAN -> {
                val previouslyPassed = if (currentValue == null) false else currentIntValue > constraintValue
                val currentlyPassed = intFieldValue + currentIntValue > constraintValue
                PassConstraintResult(
                    fieldPassed = currentlyPassed,
                    stateUpdate = intFieldValue + currentIntValue,
                    stateDelta = if (!previouslyPassed && currentlyPassed) PassConstraintResultStateDelta.ENTERED
                        else if (previouslyPassed && !currentlyPassed) PassConstraintResultStateDelta.EXITED
                        else PassConstraintResultStateDelta.UNCHANGED,
                )
            }
            SegmentConstraintOperator.SUM_GREATER_THAN_OR_EQUAL -> {
                val previouslyPassed = if (currentValue == null) false else currentIntValue >= constraintValue
                val currentlyPassed = intFieldValue + currentIntValue >= constraintValue
                PassConstraintResult(
                    fieldPassed = currentlyPassed,
                    stateUpdate = intFieldValue + currentIntValue,
                    stateDelta = if (!previouslyPassed && currentlyPassed) PassConstraintResultStateDelta.ENTERED
                        else if (previouslyPassed && !currentlyPassed) PassConstraintResultStateDelta.EXITED
                        else PassConstraintResultStateDelta.UNCHANGED,
                )
            }
            SegmentConstraintOperator.SUM_LESS_THAN -> {
                val previouslyPassed = if (currentValue == null) false else currentIntValue < constraintValue
                val currentlyPassed = intFieldValue + currentIntValue < constraintValue
                PassConstraintResult(
                    fieldPassed = currentlyPassed,
                    stateUpdate = intFieldValue + currentIntValue,
                    stateDelta = if (!previouslyPassed && currentlyPassed) PassConstraintResultStateDelta.ENTERED
                        else if (previouslyPassed && !currentlyPassed) PassConstraintResultStateDelta.EXITED
                        else PassConstraintResultStateDelta.UNCHANGED,
                )
            }
            SegmentConstraintOperator.SUM_LESS_THAN_OR_EQUAL -> {
                val previouslyPassed = if (currentValue == null) false else currentIntValue < constraintValue
                val currentlyPassed = intFieldValue + currentIntValue <= constraintValue
                PassConstraintResult(
                    fieldPassed = currentlyPassed,
                    stateUpdate = intFieldValue + currentIntValue,
                    stateDelta = if (!previouslyPassed && currentlyPassed) PassConstraintResultStateDelta.ENTERED
                        else if (previouslyPassed && !currentlyPassed) PassConstraintResultStateDelta.EXITED
                        else PassConstraintResultStateDelta.UNCHANGED,
                )
            }
        }
    }

    private fun doesFieldPassConstraintDecimal(fieldValue: Any, currentValue: Any?): PassConstraintResult {
        val floatingFieldValue = fieldValue as Double
        val currentFloatingValue = (currentValue as Double?) ?: 0.0
        val constraintValue = value.toDouble()

        return when (operator) {
            SegmentConstraintOperator.EQUAL -> PassConstraintResult(fieldPassed = (floatingFieldValue - constraintValue).absoluteValue < 0.00001, stateUpdate = null, stateDelta = PassConstraintResultStateDelta.UNCHANGED)
            SegmentConstraintOperator.NOT_EQUAL -> PassConstraintResult(fieldPassed = (floatingFieldValue - constraintValue).absoluteValue > 0.00001, stateUpdate = null, stateDelta = PassConstraintResultStateDelta.UNCHANGED)
            SegmentConstraintOperator.GREATER_THAN -> PassConstraintResult(fieldPassed = floatingFieldValue > constraintValue, stateUpdate = null, stateDelta = PassConstraintResultStateDelta.UNCHANGED)
            SegmentConstraintOperator.LESS_THAN -> PassConstraintResult(fieldPassed = floatingFieldValue < constraintValue, stateUpdate = null, stateDelta = PassConstraintResultStateDelta.UNCHANGED)
            SegmentConstraintOperator.GREATER_THAN_OR_EQUAL -> PassConstraintResult(fieldPassed = floatingFieldValue >= constraintValue, stateUpdate = null, stateDelta = PassConstraintResultStateDelta.UNCHANGED)
            SegmentConstraintOperator.LESS_THAN_OR_EQUAL -> PassConstraintResult(fieldPassed = floatingFieldValue <= constraintValue, stateUpdate = null, stateDelta = PassConstraintResultStateDelta.UNCHANGED)

            SegmentConstraintOperator.SUM_GREATER_THAN -> {
                val previouslyPassed = currentFloatingValue > constraintValue
                val currentlyPassed = floatingFieldValue + currentFloatingValue > constraintValue
                PassConstraintResult(
                    fieldPassed = currentlyPassed,
                    stateUpdate = floatingFieldValue + currentFloatingValue,
                    stateDelta = if (!previouslyPassed && currentlyPassed) PassConstraintResultStateDelta.ENTERED
                        else if (previouslyPassed && !currentlyPassed) PassConstraintResultStateDelta.EXITED
                        else PassConstraintResultStateDelta.UNCHANGED,
                )
            }
            SegmentConstraintOperator.SUM_GREATER_THAN_OR_EQUAL -> {
                val previouslyPassed = if (currentValue == null) false else currentFloatingValue >= constraintValue
                val currentlyPassed = floatingFieldValue + currentFloatingValue >= constraintValue
                PassConstraintResult(
                    fieldPassed = currentlyPassed,
                    stateUpdate = floatingFieldValue + currentFloatingValue,
                    stateDelta = if (!previouslyPassed && currentlyPassed) PassConstraintResultStateDelta.ENTERED
                        else if (previouslyPassed && !currentlyPassed) PassConstraintResultStateDelta.EXITED
                        else PassConstraintResultStateDelta.UNCHANGED,
                )
            }
            SegmentConstraintOperator.SUM_LESS_THAN -> {
                val previouslyPassed = if (currentValue == null) false else currentFloatingValue < constraintValue
                val currentlyPassed = floatingFieldValue + currentFloatingValue < constraintValue
                PassConstraintResult(
                    fieldPassed = currentlyPassed,
                    stateUpdate = floatingFieldValue + currentFloatingValue,
                    stateDelta = if (!previouslyPassed && currentlyPassed) PassConstraintResultStateDelta.ENTERED
                        else if (previouslyPassed && !currentlyPassed) PassConstraintResultStateDelta.EXITED
                        else PassConstraintResultStateDelta.UNCHANGED,
                )
            }
            SegmentConstraintOperator.SUM_LESS_THAN_OR_EQUAL -> {
                val previouslyPassed = if (currentValue == null) false else currentFloatingValue <= constraintValue
                val currentlyPassed = floatingFieldValue + currentFloatingValue <= constraintValue
                PassConstraintResult(
                    fieldPassed = currentlyPassed,
                    stateUpdate = floatingFieldValue + currentFloatingValue,
                    stateDelta = if (!previouslyPassed && currentlyPassed) PassConstraintResultStateDelta.ENTERED
                        else if (previouslyPassed && !currentlyPassed) PassConstraintResultStateDelta.EXITED
                        else PassConstraintResultStateDelta.UNCHANGED,
                )
            }
        }
    }

    private fun doesFieldPassConstraintBoolean(fieldValue: Any): PassConstraintResult {
        val booleanFieldValue = fieldValue as Boolean

        return when (operator) {
            SegmentConstraintOperator.EQUAL -> PassConstraintResult(fieldPassed = booleanFieldValue == value.toBoolean(), stateUpdate = null, stateDelta = PassConstraintResultStateDelta.UNCHANGED)
            SegmentConstraintOperator.NOT_EQUAL -> PassConstraintResult(fieldPassed = booleanFieldValue != value.toBoolean(), stateUpdate = null, stateDelta = PassConstraintResultStateDelta.UNCHANGED)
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
    val constraintRules: List<ConstraintRule>,
) {

    private val constraintFullyQualifiedNames = constraintFields.map {
        "${it.id}.${it.contractField.name}"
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

    fun containsStatefulConstraints(): Boolean {
        return constraintFields.find {
            when (it.operator) {
                SegmentConstraintOperator.SUM_LESS_THAN,
                SegmentConstraintOperator.SUM_LESS_THAN_OR_EQUAL,
                SegmentConstraintOperator.SUM_GREATER_THAN,
                SegmentConstraintOperator.SUM_GREATER_THAN_OR_EQUAL -> true
                else -> false
            }
        } != null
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
        val segmentStateUpdatedFields = mutableMapOf<String, Any>()
        val segmentStateDeltaFields = mutableMapOf<String, PassConstraintResultStateDelta>()
        val constraintContractIds = constraintFields.filter { it.contractId == contractId }

        if (constraintContractIds.isEmpty()) {
            return SegmentConstraintFieldsResult(
                approvedFields = emptyMap(),
                stateProgressedFields = emptyMap(),
                stateDeltaFields = emptyMap(),
            )
        }

        constraintContractIds.forEach { constraint ->
            val fieldValue = event[constraint.contractField.name]
            val currentFieldValue = currentState["${constraint.id}.${constraint.contractField.name}"]

            val passConstraintResult = constraint.doesFieldPassConstraint(fieldValue, currentFieldValue)

            val fieldKey = "${constraint.id}.${constraint.contractField.name}"

            segmentStateDeltaFields[fieldKey] = passConstraintResult.stateDelta
            if (passConstraintResult.fieldPassed) {
                segmentApprovedFields[fieldKey] = passConstraintResult.stateUpdate ?: fieldValue
            }
            if (passConstraintResult.stateUpdate != null) {
                segmentStateUpdatedFields[fieldKey] = passConstraintResult.stateUpdate
            }
        }

        return SegmentConstraintFieldsResult(
            segmentApprovedFields,
            segmentStateUpdatedFields,
            segmentStateDeltaFields,
        )
    }

    // TODO: this function needs some unit tests probably, all the tests are currently being done through ConstraintRule class
    fun doesPassRulesConstraints(approvedFields: Set<String>): Boolean {
        return constraintRules.map { it.satisfiesRule(approvedFields) }
            .reduceIndexed { index, currentlyPassed, value ->
                val rule = constraintRules[index - 1]
                when (rule.operation) {
                    ConstraintRuleOperation.AND -> currentlyPassed && value
                    ConstraintRuleOperation.OR -> currentlyPassed || value
                }
            }
    }

}

data class SegmentConstraintFieldsResult(
    val approvedFields: Map<String, Any?>,
    val stateProgressedFields: Map<String, Any>,
    val stateDeltaFields: Map<String, PassConstraintResultStateDelta>
)

@Serializable
data class ConstraintRule(
    val constraintId: String? = null,
    val nestedRules: List<ConstraintRule>? = null,
    val operation: ConstraintRuleOperation,
) {

    init {
        val constraintIdExists = !constraintId.isNullOrBlank()
        val nestedRulesExists = !nestedRules.isNullOrEmpty()

        require(constraintIdExists || nestedRulesExists) { "one of constraintId or nestedRules must be set" }
        require(!(constraintIdExists && nestedRulesExists)) { "both constraintId[$constraintId] and nestedRules[$nestedRules] cannot be set together" }
    }

    internal fun getAllConstraintIds(): Set<String> {
        val constraintIds = mutableSetOf<String>()

        constraintId?.let { constraintIds.add(it) }

        nestedRules?.map {
            constraintIds.addAll(it.getAllConstraintIds())
        }

        return constraintIds
    }

    internal fun satisfiesRule(passedFields: Set<String>): Boolean {
        constraintId?.let {
            return passedFields.contains(constraintId)
        }

        nestedRules?.let { rules ->
            return rules.map { it.satisfiesRule(passedFields) }
                .reduceIndexed { index, currentlyPassed, value ->
                val rule = rules[index - 1]
                when (rule.operation) {
                    ConstraintRuleOperation.AND -> currentlyPassed && value
                    ConstraintRuleOperation.OR -> currentlyPassed || value
                }
            }
        }

        throw IllegalArgumentException()
    }
}

enum class ConstraintRuleOperation {
    AND,
    OR,
}

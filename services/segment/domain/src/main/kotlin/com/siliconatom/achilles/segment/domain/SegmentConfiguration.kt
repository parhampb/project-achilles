package com.siliconatom.achilles.segment.domain

import com.siliconatom.achilles.contract.domain.ContractFieldType
import com.siliconatom.achilles.eventstore.api.AggregateRoot
import java.util.UUID
import kotlin.math.absoluteValue

class SegmentConfiguration(id: String): AggregateRoot(id) {

    private var name = ""
    private var description = ""
    private val groupingKeys = mutableListOf<SegmentGroupingKey>()
    private val constraints = mutableSetOf<SegmentConstraint>()

    init {
        registerHandler<SegmentCreatedEvent>(SegmentEvents.CREATE_SEGMENT_EVENT.name) {
            name = it.name
            description = it.description
        }
        registerHandler<SegmentGroupingKeyAddedEvent>(SegmentEvents.GROUPING_KEY_ADDED_EVENT.name) {
            groupingKeys.addAll(it.groupingKeys)
        }
        registerHandler<SegmentAddConstraintEvent>(SegmentEvents.ADD_CONSTRAINT_EVENT.name) {
            constraints.add(it.constraint)
        }
    }

    fun create(command: CreateSegmentCommand) {
        if (versionNumber != 0u) throw IllegalArgumentException()

        add(
            SegmentEvents.CREATE_SEGMENT_EVENT.name, SegmentCreatedEvent(
                command.name,
                command.description,
            )
        )
    }

    fun setGroupingKey(command: SetSegmentGroupingKeysCommand) {
        if (groupingKeys.isNotEmpty()) throw IllegalArgumentException()

        add(SegmentEvents.GROUPING_KEY_ADDED_EVENT.name, SegmentGroupingKeyAddedEvent(
            command.groupingKeys,
        ))
    }

    fun addConstraint(constraint: SegmentConstraint) {
        if (groupingKeys.isEmpty()) throw IllegalArgumentException()

        if (constraints.contains(constraint)) throw IllegalArgumentException()

        add(SegmentEvents.ADD_CONSTRAINT_EVENT.name, SegmentAddConstraintEvent(constraint))
    }

    fun contractFieldMatchesSegmentConstraints(contractId: String, event: Map<String, Any>): Map<String, Any> {
        val segmentApprovedFields = mutableMapOf<String, Any>()
        val constraintContractIds = constraints.filter { it.contractId == contractId }.toSet()

        if (constraintContractIds.isEmpty()) {
            return emptyMap()
        }

        constraintContractIds.forEach { constraint ->
            event[constraint.contractField.name]?.let { fieldValue ->
                when (constraint.contractField.type) {
                    ContractFieldType.STRING -> {
                        val stringFieldValue = fieldValue as String
                        when (constraint.operator) {
                            SegmentConstraintOperator.EQUAL -> {
                                if (stringFieldValue == constraint.value) {
                                    segmentApprovedFields[constraint.contractField.name] = stringFieldValue
                                }
                            }
                            SegmentConstraintOperator.NOT_EQUAL -> {
                                if (stringFieldValue != constraint.value) {
                                    segmentApprovedFields[constraint.contractField.name] = stringFieldValue
                                }
                            }
                            else -> throw IllegalArgumentException()
                        }
                    }
                    ContractFieldType.INTEGER -> {
                        val intFieldValue = fieldValue as Long
                        val constraintValue = constraint.value.toLong()
                        when (constraint.operator) {
                            SegmentConstraintOperator.EQUAL -> {
                                if (intFieldValue == constraintValue) {
                                    segmentApprovedFields[constraint.contractField.name] = intFieldValue
                                }
                            }
                            SegmentConstraintOperator.NOT_EQUAL -> {
                                if (intFieldValue != constraintValue) {
                                    segmentApprovedFields[constraint.contractField.name] = intFieldValue
                                }
                            }
                            SegmentConstraintOperator.GREATER_THAN -> {
                                if (intFieldValue > constraintValue) {
                                    segmentApprovedFields[constraint.contractField.name] = intFieldValue
                                }
                            }
                            SegmentConstraintOperator.LESS_THAN -> {
                                if (intFieldValue < constraintValue) {
                                    segmentApprovedFields[constraint.contractField.name] = intFieldValue
                                }
                            }
                            SegmentConstraintOperator.GREATER_THAN_OR_EQUAL -> {
                                if (intFieldValue >= constraintValue) {
                                    segmentApprovedFields[constraint.contractField.name] = intFieldValue
                                }
                            }
                            SegmentConstraintOperator.LESS_THAN_OR_EQUAL -> {
                                if (intFieldValue <= constraintValue) {
                                    segmentApprovedFields[constraint.contractField.name] = intFieldValue
                                }
                            }
                        }
                    }
                    ContractFieldType.DECIMAL -> {
                        val floatingFieldValue = fieldValue as Double
                        val constraintValue = constraint.value.toDouble()
                        when (constraint.operator) {
                            SegmentConstraintOperator.EQUAL -> {
                                if ((floatingFieldValue - constraintValue).absoluteValue < 0.00001) {
                                    segmentApprovedFields[constraint.contractField.name] = floatingFieldValue
                                }
                            }
                            SegmentConstraintOperator.NOT_EQUAL -> {
                                if ((floatingFieldValue - constraintValue).absoluteValue > 0.00001) {
                                    segmentApprovedFields[constraint.contractField.name] = floatingFieldValue
                                }
                            }
                            SegmentConstraintOperator.GREATER_THAN -> {
                                if (floatingFieldValue > constraintValue) {
                                    segmentApprovedFields[constraint.contractField.name] = floatingFieldValue
                                }
                            }
                            SegmentConstraintOperator.LESS_THAN -> {
                                if (floatingFieldValue < constraintValue) {
                                    segmentApprovedFields[constraint.contractField.name] = floatingFieldValue
                                }
                            }
                            SegmentConstraintOperator.GREATER_THAN_OR_EQUAL -> {
                                if (floatingFieldValue >= constraintValue) {
                                    segmentApprovedFields[constraint.contractField.name] = floatingFieldValue
                                }
                            }
                            SegmentConstraintOperator.LESS_THAN_OR_EQUAL -> {
                                if (floatingFieldValue <= constraintValue) {
                                    segmentApprovedFields[constraint.contractField.name] = floatingFieldValue
                                }
                            }
                        }
                    }
                }
            }
        }

        return segmentApprovedFields
    }

    fun getGroupingKeys(): List<SegmentGroupingKey> {
        return groupingKeys
    }

    fun getConstraints(): Set<SegmentConstraint> {
        return constraints
    }

    fun isGroupingKeysPartOfEvent(event: Map<String, Any>): Boolean {
        val groupingKeyNames = groupingKeys.map { it.contractField.name }
        return event.keys.containsAll(groupingKeyNames)
    }

    fun containsContractIdConstraint(contractId: UUID): Boolean {
        return constraints.find { it.contractId == contractId.toString() } != null
    }

    fun getGroupingValuesFromEvent(event: Map<String, Any>): List<Any> {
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

    // TODO this means that we currently have a constraint where field names are unique globally
    fun areConstraintsMet(existingFields: Map<String, Any>): Boolean {
        val constraintNames = constraints.map { it.contractField.name }.toSet()

        return existingFields.keys == constraintNames
    }

}

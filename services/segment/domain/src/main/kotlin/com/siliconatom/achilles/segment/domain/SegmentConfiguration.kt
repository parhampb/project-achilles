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

    fun getGroupingKeys(): List<SegmentGroupingKey> {
        return groupingKeys
    }

    fun getConstraints(): Set<SegmentConstraint> {
        return constraints
    }

}

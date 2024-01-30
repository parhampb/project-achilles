package com.siliconatom.achilles.segment.domain

import com.siliconatom.achilles.eventstore.api.AggregateRoot

class SegmentConfiguration(id: String): AggregateRoot(id) {

    private var name = ""
    private var description = ""
    private val groupingKeys = mutableListOf<SegmentGroupingKey>()
    private val entryConstraints = mutableSetOf<SegmentConstraint>()
    private val exitConstraints = mutableSetOf<SegmentConstraint>()

    init {
        registerHandler<SegmentCreatedEvent>(SegmentEvents.CREATE_SEGMENT_EVENT.name) {
            name = it.name
            description = it.description
        }
        registerHandler<SegmentGroupingKeyAddedEvent>(SegmentEvents.GROUPING_KEY_ADDED_EVENT.name) {
            groupingKeys.addAll(it.groupingKeys)
        }
        registerHandler<SegmentAddEntryConstraintEvent>(SegmentEvents.ADD_ENTRY_CONSTRAINT_EVENT.name) {
            entryConstraints.add(it.constraint)
        }
        registerHandler<SegmentAddExitConstraintEvent>(SegmentEvents.ADD_EXIT_CONSTRAINT_EVENT.name) {
            exitConstraints.add(it.constraint)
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

    fun addEntryConstraint(constraint: SegmentConstraint) {
        if (groupingKeys.isEmpty()) throw IllegalArgumentException()

        if (entryConstraints.contains(constraint)) throw IllegalArgumentException()

        add(SegmentEvents.ADD_ENTRY_CONSTRAINT_EVENT.name, SegmentAddEntryConstraintEvent(constraint))
    }

    internal fun addExitConstraint(constraint: SegmentConstraint) {
        if (groupingKeys.isEmpty()) throw IllegalArgumentException()

        if (entryConstraints.isEmpty()) throw IllegalArgumentException()

        if (exitConstraints.contains(constraint)) throw IllegalArgumentException()

        add(SegmentEvents.ADD_EXIT_CONSTRAINT_EVENT.name, SegmentAddExitConstraintEvent(constraint))
    }

}

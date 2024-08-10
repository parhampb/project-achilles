package com.siliconatom.achilles.segment.domain

import com.siliconatom.achilles.common.TimeService
import com.siliconatom.achilles.eventstore.api.AggregateRoot

class SegmentConfiguration(id: String, private val timeService: TimeService): AggregateRoot(id) {

    private var name = ""
    private var description = ""
    private val groupingKeys = mutableListOf<SegmentGroupingKey>()
    private val entryConstraints = mutableSetOf<SegmentConstraint>()
    private var rulesEngine = listOf<ConstraintRule>()

    init {
        registerHandler<SegmentCreatedEvent>(SegmentEvents.CREATE_SEGMENT_EVENT.name) {
            name = it.name
            description = it.description
        }
        registerHandler<SegmentGroupingKeyAddedEvent>(SegmentEvents.GROUPING_KEY_ADDED_EVENT.name) {
            groupingKeys.addAll(it.groupingKeys)
        }
        registerHandler<SegmentAddEntryConstraintEvent>(SegmentEvents.ADD_CONSTRAINT_EVENT.name) {
            entryConstraints.add(it.constraint)
        }
        registerHandler<SegmentSetConstraintRulesEngineEvent>(SegmentEvents.SET_CONSTRAINT_RULES_ENGINE_EVENT.name) {
            rulesEngine = it.rules
        }
        registerHandler<SegmentResetRequestEvent>(SegmentEvents.REQUEST_SEGMENT_DATA_RESET_EVENT.name) {}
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

        if (entryConstraints.contains(constraint)) throw IllegalArgumentException()

        add(SegmentEvents.ADD_CONSTRAINT_EVENT.name, SegmentAddEntryConstraintEvent(constraint))
    }

    fun setConstraintRulesEngine(command: SetConstraintRulesEngineCommand) {
        if (groupingKeys.isEmpty()) throw IllegalArgumentException()

        if (entryConstraints.isEmpty()) throw IllegalArgumentException()

        val existingConstraintIds = entryConstraints.map { it.id }.toSet()

        command.rules
            .map { it.getAllConstraintIds() }
            .forEach {
                if (!existingConstraintIds.containsAll(it)) throw IllegalArgumentException()
            }

        add(SegmentEvents.SET_CONSTRAINT_RULES_ENGINE_EVENT.name, SegmentSetConstraintRulesEngineEvent(command.rules))
    }

    fun requestDataReset() {
        add(SegmentEvents.REQUEST_SEGMENT_DATA_RESET_EVENT.name, SegmentResetRequestEvent(timeService.now()))
    }

}

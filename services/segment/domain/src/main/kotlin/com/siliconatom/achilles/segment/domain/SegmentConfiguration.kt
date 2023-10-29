package com.siliconatom.achilles.segment.domain

import com.siliconatom.achilles.eventstore.api.AggregateRoot

class SegmentConfiguration(id: String): AggregateRoot(id) {

    private var name = ""
    private var description = ""
    private val groupingKeys = mutableListOf<SegmentGroupingKey>()


    init {
        registerHandler<SegmentCreatedEvent>(SegmentEvents.CREATE_SEGMENT_EVENT.name) {
            name = it.name
            description = it.description
        }
        registerHandler<SegmentGroupingKeyAddedEvent>(SegmentEvents.GROUPING_KEY_ADDED_EVENT.name) {
            groupingKeys.addAll(it.groupingKeys)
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

}

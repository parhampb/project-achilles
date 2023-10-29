package com.siliconatom.achilles.segment.domain

import com.siliconatom.achilles.eventstore.api.AggregateRoot

class SegmentConfiguration(id: String): AggregateRoot(id) {

    private var name = ""
    private var description = ""


    init {
        registerHandler<SegmentCreatedEvent>(SegmentEvents.CREATE_SEGMENT_EVENT.name) {
            name = it.name
            description = it.description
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

}

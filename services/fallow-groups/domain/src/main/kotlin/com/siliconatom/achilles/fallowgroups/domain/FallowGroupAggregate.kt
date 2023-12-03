package com.siliconatom.achilles.fallowgroups.domain

import com.siliconatom.achilles.eventstore.api.AggregateRoot
import java.util.UUID

class FallowGroupAggregate(id: String): AggregateRoot(id) {

    private var name: String = ""
    private var description: String = ""
    private var segmentId: UUID? = null
    private var inclusionPercentage: Int = 100

    init {
        registerHandler<FallowGroupInitialisedEvent>(FallowGroupEvents.FALLOW_GROUP_INITIALISED_EVENT.name) {
            name = it.name
            description = it.description
        }
        registerHandler<SegmentLinkedEvent>(FallowGroupEvents.SEGMENT_LINKED_EVENT.name) {
            segmentId = it.segmentId
        }
    }

    fun create(command: CreateFallowGroupCommand) {
        if (this.versionNumber != 0u) throw IllegalArgumentException()

        add(FallowGroupEvents.FALLOW_GROUP_INITIALISED_EVENT.name, FallowGroupInitialisedEvent(command.name, command.description))
        add(FallowGroupEvents.SEGMENT_LINKED_EVENT.name, SegmentLinkedEvent(command.segmentId))
    }

    fun setRandomisedInclusionPercentage() {

    }

    fun setRollingExitFromGroup() {

    }

}
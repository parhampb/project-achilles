package com.siliconatom.achilles.fallowgroups.domain

import com.siliconatom.achilles.common.serialiser.GroupingKeysSerialiser
import com.siliconatom.achilles.eventstore.api.AggregateRoot

class FallowGroupAccountAggregate(
    id: String,
    private val configAggregate: FallowGroupAggregate,
    private val randomInclusionDecider: RandomInclusionDecider,
): AggregateRoot(id) {

    init {
        registerHandler<SegmentGroupingKeyEnteredFallowGroupEvent>(FallowGroupEvents.SEGMENT_GROUPING_KEY_ENTERED_FALLOW_GROUP_EVENT.name) { }
        registerHandler<SegmentGroupingKeyExcludedFromFallowGroupEvent>(FallowGroupEvents.SEGMENT_GROUPING_KEY_EXCLUDED_FROM_FALLOW_GROUP_EVENT.name) { }
    }

    fun addToFallowGroup(command: AddToFallowGroupCommand) {
        if (!configAggregate.inclusionEventSet) {
            throw IllegalArgumentException()
        }

        val decideModel = randomInclusionDecider.decide(configAggregate.inclusionPercentage)
        val groupingKeySerialised = GroupingKeysSerialiser.encode(command.groupingKeys)
        if (decideModel.outcome == DecideModelOutcome.INCLUDED) {
            add(FallowGroupEvents.SEGMENT_GROUPING_KEY_ENTERED_FALLOW_GROUP_EVENT.name, SegmentGroupingKeyEnteredFallowGroupEvent(command.segmentId, groupingKeySerialised, decideModel))
        } else {
            add(FallowGroupEvents.SEGMENT_GROUPING_KEY_EXCLUDED_FROM_FALLOW_GROUP_EVENT.name, SegmentGroupingKeyExcludedFromFallowGroupEvent(command.segmentId, groupingKeySerialised, decideModel))
        }
    }
}
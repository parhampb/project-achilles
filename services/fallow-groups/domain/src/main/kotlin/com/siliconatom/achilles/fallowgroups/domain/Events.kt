package com.siliconatom.achilles.fallowgroups.domain

import com.siliconatom.achilles.common.serialiser.UUIDSerialiser
import kotlinx.serialization.Serializable
import java.util.UUID

const val FALLOW_GROUP_STREAM = "FALLOW_GROUP"

enum class FallowGroupEvents {
    FALLOW_GROUP_INITIALISED_EVENT,
    SEGMENT_LINKED_EVENT,
    RANDOMISED_INCLUSION_SET_EVENT,
    ROLLING_EXIT_SET_EVENT,
    SEGMENT_GROUPING_KEY_ENTERED_FALLOW_GROUP_EVENT,
    SEGMENT_GROUPING_KEY_EXCLUDED_FROM_FALLOW_GROUP_EVENT,
}

@Serializable
data class FallowGroupInitialisedEvent(
    val name: String,
    val description: String,
)

@Serializable
data class SegmentLinkedEvent(
    @Serializable(with = UUIDSerialiser::class)
    val segmentId: UUID,
)

@Serializable
data class RandomisedInclusionSetEvent(
    val percentage: UInt,
)

@Serializable
data class SegmentGroupingKeyEnteredFallowGroupEvent(
    @Serializable(with = UUIDSerialiser::class)
    val segmentId: UUID,
    val groupingKeys: String,
    val outcome: DecideModel,
)

@Serializable
data class SegmentGroupingKeyExcludedFromFallowGroupEvent(
    @Serializable(with = UUIDSerialiser::class)
    val segmentId: UUID,
    val groupingKeys: String,
    val outcome: DecideModel,
)

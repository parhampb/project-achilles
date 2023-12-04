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
    val seed: Long,
)

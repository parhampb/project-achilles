package com.siliconatom.achilles.segment.ktorhttp

import com.siliconatom.achilles.segment.domain.*
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class CreateSegmentRequest(
    val name: String,
    val description: String,
) {
    fun toCommand() = CreateSegmentCommand(name, description)
}

@Serializable
data class SetSegmentGroupingKeysRequest(
    val groupingKeys: List<SegmentGroupingKey>,
) {
    fun toCommand(segmentId: UUID) = SetSegmentGroupingKeysCommand(segmentId, groupingKeys)
}

@Serializable
data class UpdateSegmentConstraintsRequest(
    val addedConstraints: List<SegmentConstraint>,
) {
    fun toCommand(segmentId: UUID) = UpdateSegmentConstraintsCommand(segmentId, addedConstraints, removedConstraints = emptyList())
}

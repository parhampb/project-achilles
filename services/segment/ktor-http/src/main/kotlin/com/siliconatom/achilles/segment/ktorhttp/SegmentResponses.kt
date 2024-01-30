package com.siliconatom.achilles.segment.ktorhttp

import com.siliconatom.achilles.segment.domain.Segment
import com.siliconatom.achilles.segment.domain.SegmentConstraint
import com.siliconatom.achilles.segment.domain.SegmentGroupingKey
import kotlinx.serialization.Serializable

@Serializable
data class CreateSegmentResponse(
    val segmentId: String,
)

@Serializable
data class SegmentModelResponse(
    val contractId: String,
    val name: String,
    val description: String,
    val groupingKeys: List<SegmentGroupingKey>,
    val constraintFields: Set<SegmentConstraint>,
) {
    companion object {
        fun from(segment: Segment): SegmentModelResponse {
            return SegmentModelResponse(
                segment.id.toString(),
                segment.name,
                segment.description,
                segment.groupingKeys,
                segment.entryConstraintFields,
            )
        }
    }
}

package com.siliconatom.achilles.segment.ktorhttp

import com.siliconatom.achilles.segment.domain.ConstraintRule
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
    val segmentId: String,
    val name: String,
    val description: String,
    val groupingKeys: List<SegmentGroupingKey>,
    val constraintFields: Set<SegmentConstraint>,
    val constraintRules: List<ConstraintRule>,
) {
    companion object {
        fun from(segment: Segment): SegmentModelResponse {
            return SegmentModelResponse(
                segment.id.toString(),
                segment.name,
                segment.description,
                segment.groupingKeys,
                segment.constraintFields,
                segment.constraintRules,
            )
        }
    }
}

@Serializable
data class UpdateSegmentConstraintFieldsResponse(
    val addedConstraints: List<SegmentConstraint>,
)

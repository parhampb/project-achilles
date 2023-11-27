package com.siliconatom.achilles.segment.domain

import java.util.UUID

data class Segment(
    val id: UUID,
    val name: String,
    val description: String,
    val groupingKeys: List<SegmentGroupingKey>,
    val constraintFields: Set<SegmentConstraint>,
)

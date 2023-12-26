package com.siliconatom.achilles.segmentprocessor.domain

import com.siliconatom.achilles.segment.domain.Segment

typealias SegmentEventPayload = Map<String, Any?>

data class SegmentGroup(
    val segment: Segment,
    val groupingKey: List<Any>,
)

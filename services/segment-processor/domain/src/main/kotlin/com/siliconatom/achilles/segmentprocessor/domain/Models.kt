package com.siliconatom.achilles.segmentprocessor.domain

import com.siliconatom.achilles.segment.domain.Segment

typealias SegmentEventPayload = Map<String, Any?>
typealias SegmentStatePayload = Map<String, Any>

data class SegmentGroup(
    val segment: Segment,
    val groupingKey: List<Any>,
)

data class SegmentGroupPayloadResult(
    val eventPayload: SegmentEventPayload,
    val statePayload: SegmentStatePayload,
    val currentStatus: SegmentGroupStatus,
)

enum class SegmentGroupStatus {
    PENDING,
    ENTERED,
    EXITED,
}

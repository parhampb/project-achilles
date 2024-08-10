package com.siliconatom.achilles.segmentprocessor.domain

import com.siliconatom.achilles.segment.domain.Segment
import java.util.*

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
) {
    companion object {
        fun empty() = SegmentGroupPayloadResult(
            eventPayload = mutableMapOf(),
            statePayload = mutableMapOf(),
            currentStatus = SegmentGroupStatus.PENDING,
        )
    }
}

enum class SegmentGroupStatus {
    PENDING,
    ENTERED,
    EXITED,
}

data class ContractEventPayload(
    val contractId: UUID,
    val payload: Map<String, Any>,
)

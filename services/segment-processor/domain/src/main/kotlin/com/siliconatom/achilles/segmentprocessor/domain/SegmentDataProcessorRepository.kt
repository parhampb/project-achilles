package com.siliconatom.achilles.segmentprocessor.domain

import com.siliconatom.achilles.segment.domain.Segment

interface SegmentDataProcessorRepository {
    fun progress(newFields: Map<SegmentGroup, SegmentEventPayload>, stateUpdates: Map<SegmentGroup, SegmentStatePayload>)
    fun saveEntry(fields: Map<SegmentGroup, SegmentEventPayload>)
    fun saveExit(fields: Map<SegmentGroup, SegmentEventPayload>)

    fun batchLoad(segmentGroups: List<SegmentGroup>): Map<SegmentGroup, SegmentGroupPayloadResult>

    fun batchLoad(segment: Segment, groupingKeys: Set<List<Any>>): Map<List<Any>, SegmentGroupPayloadResult>
}

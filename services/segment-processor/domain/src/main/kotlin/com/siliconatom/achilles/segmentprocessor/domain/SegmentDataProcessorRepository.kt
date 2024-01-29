package com.siliconatom.achilles.segmentprocessor.domain

interface SegmentDataProcessorRepository {
    fun progress(newFields: Map<SegmentGroup, SegmentEventPayload>, stateUpdates: Map<SegmentGroup, SegmentStatePayload>)
    fun save(fields: Map<SegmentGroup, SegmentEventPayload>)

    fun batchLoad(segmentGroups: List<SegmentGroup>): Map<SegmentGroup, SegmentGroupPayloadResult>
}

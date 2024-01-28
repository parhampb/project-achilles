package com.siliconatom.achilles.segmentprocessor.domain

interface SegmentDataProcessorRepository {
    fun progress(newFields: Map<SegmentGroup, SegmentEventPayload>)
    fun save(fields: Map<SegmentGroup, SegmentEventPayload>)

    fun batchLoad(segmentGroups: List<SegmentGroup>): Map<SegmentGroup, SegmentEventPayload>
}

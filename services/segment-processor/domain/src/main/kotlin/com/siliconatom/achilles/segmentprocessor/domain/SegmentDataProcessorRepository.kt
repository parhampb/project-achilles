package com.siliconatom.achilles.segmentprocessor.domain

import com.siliconatom.achilles.segment.domain.Segment

interface SegmentDataProcessorRepository {
    fun load(segment: Segment, groupingKeys: List<Any>): Map<String, Any?>
    fun progress(segment: Segment, groupingKeys: List<Any>, newFields: Map<String, Any?>)
    fun progress(newFields: Map<SegmentGroup, SegmentEventPayload>)
    fun save(segment: Segment, groupingKeys: List<Any>, fields: Map<String, Any?>)
    fun save(fields: Map<SegmentGroup, SegmentEventPayload>)

    fun batchLoad(segmentGroups: List<SegmentGroup>): Map<SegmentGroup, SegmentEventPayload>
}

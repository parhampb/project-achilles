package com.siliconatom.achilles.segmentprocessor.domain

import java.util.UUID

interface SegmentDataProcessorRepository {
    fun load(segmentId: UUID, groupingKeys: List<Any>): Map<String, Any?>
    fun progress(segmentId: UUID, groupingKeys: List<Any>, newFields: Map<String, Any?>)
    fun save(segmentId: UUID, groupingKeys: List<Any>, fields: Map<String, Any?>)
}
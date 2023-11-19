package com.siliconatom.achilles.segmentprocessor.domain

interface SegmentDataProcessorRepository {
    fun load(segmentId: String, groupingKeys: List<Any>): Map<String, Any>
    fun progress(segmentId: String, groupingKeys: List<Any>, newFields: Map<String, Any>)
    fun save(segmentId: String, groupingKeys: List<Any>, fields: Map<String, Any>)
}
package com.siliconatom.achilles.segmentprocessor.domain

import com.siliconatom.achilles.segment.domain.SegmentConfiguration

interface SegmentDataProcessorRepository {
    fun load(segment: SegmentConfiguration, groupingKeys: List<Any>): Map<String, Any>
    fun progress(segment: SegmentConfiguration, groupingKeys: List<Any>, newFields: Map<String, Any>)
    fun save(segment: SegmentConfiguration, groupingKeys: List<Any>, fields: Map<String, Any>)
}
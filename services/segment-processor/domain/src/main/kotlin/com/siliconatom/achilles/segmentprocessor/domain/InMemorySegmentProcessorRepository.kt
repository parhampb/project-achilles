package com.siliconatom.achilles.segmentprocessor.domain

import com.siliconatom.achilles.segment.domain.SegmentConfiguration
import com.siliconatom.achilles.segment.domain.SegmentGroupingKey

class InMemorySegmentProcessorRepository: SegmentDataProcessorRepository {

    /// Segment collection -> Grouping Keys constraints -> Field Entries map -> Completed flag
    private val groupingKeyMaps = mutableMapOf<String, MutableMap<List<Any>, MutableMap<String, Any>>>()
    private val groupingKeyCompleted = mutableMapOf<String, MutableSet<List<Any>>>()

    override fun load(segment: SegmentConfiguration, groupingKeys: List<Any>): Map<String, Any> {
        return groupingKeyMaps[segment.id]?.get(groupingKeys) ?: emptyMap()
    }

    override fun progress(segment: SegmentConfiguration, groupingKeys: List<Any>, newFields: Map<String, Any>) {
        val segmentData = groupingKeyMaps.computeIfAbsent(segment.id) { mutableMapOf() }
        val segmentFieldValues = segmentData.computeIfAbsent(groupingKeys) { mutableMapOf() }

        segmentFieldValues.putAll(newFields)
    }

    override fun save(segment: SegmentConfiguration, groupingKeys: List<Any>, fields: Map<String, Any>) {
        val segmentData = groupingKeyMaps.computeIfAbsent(segment.id) { mutableMapOf() }
        val segmentFieldValues = segmentData.computeIfAbsent(groupingKeys) { mutableMapOf() }

        segmentFieldValues.putAll(fields)

        val groupingKeysSet = groupingKeyCompleted.computeIfAbsent(segment.id) { mutableSetOf() }
        groupingKeysSet.add(groupingKeys)
    }

    internal fun getGroupingKeyMap(segmentId: String, groupingKeys: List<Any>): Map<String, Any> {
        return groupingKeyMaps[segmentId]?.get(groupingKeys) ?: emptyMap()
    }

    internal fun isGroupingKeyCompleted(segmentId: String, groupingKeys: List<Any>): Boolean {
        return groupingKeyMaps[segmentId]?.containsKey(groupingKeys) ?: false
    }

    internal fun setGroupingKeyMap(segmentId: String, groupingKeys: List<Any>, data: Map<String, Any>) {
        val segmentData = groupingKeyMaps.computeIfAbsent(segmentId) { mutableMapOf() }
        val segmentFieldValues = segmentData.computeIfAbsent(groupingKeys) { mutableMapOf() }

        segmentFieldValues.putAll(data)
    }

}

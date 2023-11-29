package com.siliconatom.achilles.segmentprocessor.domain

import com.siliconatom.achilles.segment.domain.Segment
import com.siliconatom.achilles.segment.domain.SegmentConfiguration
import com.siliconatom.achilles.segment.domain.SegmentGroupingKey
import java.util.UUID

class InMemorySegmentProcessorRepository: SegmentDataProcessorRepository {

    /// Segment collection -> Grouping Keys constraints -> Field Entries map -> Completed flag
    private val groupingKeyMaps = mutableMapOf<UUID, MutableMap<List<Any>, MutableMap<String, Any?>>>()
    private val groupingKeyCompleted = mutableMapOf<UUID, MutableSet<List<Any>>>()

    override fun load(segment: Segment, groupingKeys: List<Any>): Map<String, Any?> {
        return groupingKeyMaps[segment.id]?.get(groupingKeys) ?: emptyMap()
    }

    override fun progress(segment: Segment, groupingKeys: List<Any>, newFields: Map<String, Any?>) {
        val segmentData = groupingKeyMaps.computeIfAbsent(segment.id) { mutableMapOf() }
        val segmentFieldValues = segmentData.computeIfAbsent(groupingKeys) { mutableMapOf() }

        segmentFieldValues.putAll(newFields)
    }

    override fun save(segment: Segment, groupingKeys: List<Any>, fields: Map<String, Any?>) {
        val segmentData = groupingKeyMaps.computeIfAbsent(segment.id) { mutableMapOf() }
        val segmentFieldValues = segmentData.computeIfAbsent(groupingKeys) { mutableMapOf() }

        segmentFieldValues.putAll(fields)

        val groupingKeysSet = groupingKeyCompleted.computeIfAbsent(segment.id) { mutableSetOf() }
        groupingKeysSet.add(groupingKeys)
    }

    internal fun getGroupingKeyMap(segmentId: UUID, groupingKeys: List<Any>): Map<String, Any?> {
        return groupingKeyMaps[segmentId]?.get(groupingKeys) ?: emptyMap()
    }

    internal fun isGroupingKeyCompleted(segmentId: UUID, groupingKeys: List<Any>): Boolean {
        return groupingKeyMaps[segmentId]?.containsKey(groupingKeys) ?: false
    }

    internal fun setGroupingKeyMap(segmentId: UUID, groupingKeys: List<Any>, data: Map<String, Any?>) {
        val segmentData = groupingKeyMaps.computeIfAbsent(segmentId) { mutableMapOf() }
        val segmentFieldValues = segmentData.computeIfAbsent(groupingKeys) { mutableMapOf() }

        segmentFieldValues.putAll(data)
    }

}

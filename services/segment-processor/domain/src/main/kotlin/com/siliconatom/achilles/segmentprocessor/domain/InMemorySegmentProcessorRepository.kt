package com.siliconatom.achilles.segmentprocessor.domain

import com.siliconatom.achilles.segment.domain.Segment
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

    override fun progress(newFields: Map<SegmentGroup, SegmentEventPayload>) {
        newFields.entries.forEach {
            val segment = it.key.segment
            val groupingKeys = it.key.groupingKey

            val segmentData = groupingKeyMaps.computeIfAbsent(segment.id) { mutableMapOf() }
            val segmentFieldValues = segmentData.computeIfAbsent(groupingKeys) { mutableMapOf() }

            segmentFieldValues.putAll(it.value)
        }
    }

    override fun save(segment: Segment, groupingKeys: List<Any>, fields: Map<String, Any?>) {
        val segmentData = groupingKeyMaps.computeIfAbsent(segment.id) { mutableMapOf() }
        val segmentFieldValues = segmentData.computeIfAbsent(groupingKeys) { mutableMapOf() }

        segmentFieldValues.putAll(fields)

        val groupingKeysSet = groupingKeyCompleted.computeIfAbsent(segment.id) { mutableSetOf() }
        groupingKeysSet.add(groupingKeys)
    }

    override fun save(fields: Map<SegmentGroup, SegmentEventPayload>) {
        fields.entries.forEach {
            val segment = it.key.segment
            val groupingKeys = it.key.groupingKey

            val fieldsData = it.value

            val segmentData = groupingKeyMaps.computeIfAbsent(segment.id) { mutableMapOf() }
            val segmentFieldValues = segmentData.computeIfAbsent(groupingKeys) { mutableMapOf() }

            segmentFieldValues.putAll(fieldsData)

            val groupingKeysSet = groupingKeyCompleted.computeIfAbsent(segment.id) { mutableSetOf() }
            groupingKeysSet.add(groupingKeys)
        }
    }

    override fun batchLoad(segmentGroups: List<SegmentGroup>): Map<SegmentGroup, SegmentEventPayload> {
        val segmentGroupsResult = mutableMapOf<SegmentGroup, SegmentEventPayload>()
        segmentGroups.forEach { segmentGroup ->
            val existingFields = groupingKeyMaps[segmentGroup.segment.id]?.get(segmentGroup.groupingKey) ?: emptyMap()
            segmentGroupsResult[segmentGroup] = existingFields
        }
        return segmentGroupsResult
    }

    internal fun getGroupingKeyMap(segmentId: UUID, groupingKeys: List<Any>): Map<String, Any?>? {
        return groupingKeyMaps[segmentId]?.get(groupingKeys)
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

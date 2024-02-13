package com.siliconatom.achilles.segmentprocessor.domain

import java.util.UUID

class InMemorySegmentProcessorRepository: SegmentDataProcessorRepository {

    /// Segment collection -> Grouping Keys constraints -> Field Entries event payload + Field Entries event state
    private val groupingKeyMaps = mutableMapOf<UUID, MutableMap<List<Any>, Pair<MutableMap<String, Any?>, MutableMap<String, Any>>>>()
    private val groupingKeyCompleted = mutableMapOf<UUID, MutableSet<List<Any>>>()

    override fun progress(newFields: Map<SegmentGroup, SegmentEventPayload>, stateUpdates: Map<SegmentGroup, SegmentStatePayload>) {
        newFields.entries.forEach {
            val segment = it.key.segment
            val groupingKeys = it.key.groupingKey

            val segmentData = groupingKeyMaps.computeIfAbsent(segment.id) { mutableMapOf() }
            val segmentFieldValues = segmentData.computeIfAbsent(groupingKeys) { Pair(mutableMapOf(), mutableMapOf()) }

            segmentFieldValues.first.putAll(it.value)
        }

        stateUpdates.entries.forEach {
            val segment = it.key.segment
            val groupingKeys = it.key.groupingKey

            val segmentData = groupingKeyMaps.computeIfAbsent(segment.id) { mutableMapOf() }
            val segmentFieldValues = segmentData.computeIfAbsent(groupingKeys) { Pair(mutableMapOf(), mutableMapOf()) }

            segmentFieldValues.second.putAll(it.value)
        }
    }

    override fun saveEntry(fields: Map<SegmentGroup, SegmentEventPayload>) {
        fields.entries.forEach {
            val segment = it.key.segment
            val groupingKeys = it.key.groupingKey

            val fieldsData = it.value

            val segmentData = groupingKeyMaps.computeIfAbsent(segment.id) { mutableMapOf() }
            val segmentFieldValues = segmentData.computeIfAbsent(groupingKeys) { Pair(mutableMapOf(), mutableMapOf()) }

            segmentFieldValues.first.putAll(fieldsData)

            val groupingKeysSet = groupingKeyCompleted.computeIfAbsent(segment.id) { mutableSetOf() }
            groupingKeysSet.add(groupingKeys)
        }
    }

    override fun saveExit(fields: Map<SegmentGroup, SegmentEventPayload>) {
        // TODO add logic for this
    }

    override fun batchLoad(segmentGroups: List<SegmentGroup>): Map<SegmentGroup, SegmentGroupPayloadResult> {
        val segmentGroupsResult = mutableMapOf<SegmentGroup, SegmentGroupPayloadResult>()
        segmentGroups.forEach { segmentGroup ->
            val existingFields = groupingKeyMaps[segmentGroup.segment.id]?.get(segmentGroup.groupingKey)?.first ?: emptyMap()
            val statePayload = groupingKeyMaps[segmentGroup.segment.id]?.get(segmentGroup.groupingKey)?.second ?: emptyMap()
            segmentGroupsResult[segmentGroup] = SegmentGroupPayloadResult(existingFields, statePayload)
        }
        return segmentGroupsResult
    }

    internal fun getGroupingKeyMap(segmentId: UUID, groupingKeys: List<Any>): SegmentGroupPayloadResult? {
        return groupingKeyMaps[segmentId]?.get(groupingKeys)?.let { SegmentGroupPayloadResult(it.first, it.second) }
    }

    internal fun isGroupingKeyCompleted(segmentId: UUID, groupingKeys: List<Any>): Boolean {
        return groupingKeyMaps[segmentId]?.containsKey(groupingKeys) ?: false
    }

    internal fun setGroupingKeyMap(segmentId: UUID, groupingKeys: List<Any>, data: Map<String, Any?>, state: Map<String, Any> = emptyMap()) {
        val segmentData = groupingKeyMaps.computeIfAbsent(segmentId) { mutableMapOf() }
        val segmentFieldValues = segmentData.computeIfAbsent(groupingKeys) { Pair(mutableMapOf(), mutableMapOf()) }

        segmentFieldValues.first.putAll(data)
        segmentFieldValues.second.putAll(state)
    }

}

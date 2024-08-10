package com.siliconatom.achilles.segmentprocessor.domain

import com.siliconatom.achilles.segment.domain.Segment
import java.util.UUID

class InMemorySegmentProcessorRepository: SegmentDataProcessorRepository {
    private val currentFields = mutableMapOf<InternalSegmentGroup, SegmentEventPayload>()
    private val currentStateFields = mutableMapOf<InternalSegmentGroup, SegmentStatePayload>()

    private val segmentGroupsCurrentStatus = mutableMapOf<InternalSegmentGroup, SegmentGroupStatus>()

    override fun progress(newFields: Map<SegmentGroup, SegmentEventPayload>, stateUpdates: Map<SegmentGroup, SegmentStatePayload>) {
        newFields.entries.forEach {
            val internalSegmentGroup = InternalSegmentGroup.from(it.key)

            val groupingCurrentFields = currentFields[internalSegmentGroup] ?: emptyMap()
            val groupingAllFields = groupingCurrentFields + it.value
            currentFields[internalSegmentGroup] = groupingAllFields

            segmentGroupsCurrentStatus.putIfAbsent(internalSegmentGroup, SegmentGroupStatus.PENDING)
        }

        stateUpdates.entries.forEach {
            val internalSegmentGroup = InternalSegmentGroup.from(it.key)

            val groupingCurrentStateFields = currentStateFields[internalSegmentGroup] ?: emptyMap()
            val groupingAllStateFields = groupingCurrentStateFields + it.value
            currentStateFields[internalSegmentGroup] = groupingAllStateFields

            segmentGroupsCurrentStatus.putIfAbsent(internalSegmentGroup, SegmentGroupStatus.PENDING)
        }
    }

    override fun saveEntry(fields: Map<SegmentGroup, SegmentEventPayload>) {
        fields.entries.forEach {
            val internalSegmentGroup = InternalSegmentGroup.from(it.key)

            val groupingCurrentFields = currentFields[internalSegmentGroup] ?: emptyMap()
            val groupingAllFields = groupingCurrentFields + it.value
            currentFields[internalSegmentGroup] = groupingAllFields

            segmentGroupsCurrentStatus[internalSegmentGroup] = SegmentGroupStatus.ENTERED
        }
    }

    override fun saveExit(fields: Map<SegmentGroup, SegmentEventPayload>) {
        fields.entries.forEach {
            val internalSegmentGroup = InternalSegmentGroup.from(it.key)

            val groupingCurrentFields = currentFields[internalSegmentGroup] ?: emptyMap()
            val groupingAllFields = groupingCurrentFields + it.value
            currentFields[internalSegmentGroup] = groupingAllFields

            segmentGroupsCurrentStatus[internalSegmentGroup] = SegmentGroupStatus.EXITED
        }
    }

    override fun batchLoad(segmentGroups: List<SegmentGroup>): Map<SegmentGroup, SegmentGroupPayloadResult> {
        val segmentGroupsResult = mutableMapOf<SegmentGroup, SegmentGroupPayloadResult>()
        segmentGroups.forEach { segmentGroup ->
            val internalSegmentGroup = InternalSegmentGroup.from(segmentGroup)

            val existingFields = currentFields[internalSegmentGroup] ?: emptyMap()
            val statePayload = currentStateFields[internalSegmentGroup] ?: emptyMap()
            val currentStatus = segmentGroupsCurrentStatus[internalSegmentGroup] ?: SegmentGroupStatus.PENDING
            segmentGroupsResult[segmentGroup] = SegmentGroupPayloadResult(existingFields, statePayload, currentStatus)
        }
        return segmentGroupsResult
    }

    override fun batchLoad(segment: Segment, groupingKeys: Set<List<Any>>): Map<List<Any>, SegmentGroupPayloadResult> {
        val results = mutableMapOf<List<Any>, SegmentGroupPayloadResult>()
        groupingKeys.forEach { groupingKey ->
            val internalSegmentGroup = InternalSegmentGroup(segment.id, groupingKey)

            if (currentFields.containsKey(internalSegmentGroup) || currentStateFields.containsKey(internalSegmentGroup)) {
                val existingFields = currentFields[internalSegmentGroup] ?: emptyMap()
                val statePayload = currentStateFields[internalSegmentGroup] ?: emptyMap()
                val currentStatus = segmentGroupsCurrentStatus[internalSegmentGroup] ?: SegmentGroupStatus.PENDING

                results[groupingKey] = SegmentGroupPayloadResult(existingFields, statePayload, currentStatus)
            }
        }
        return results
    }

    internal fun getGroupingKeyMap(segmentId: UUID, groupingKeys: List<Any>): SegmentGroupPayloadResult? {
        val internalSegmentGroup = InternalSegmentGroup(
            segmentId,
            groupingKeys,
        )
        val existingPayload = currentFields[internalSegmentGroup] ?: emptyMap()
        val statePayload = currentStateFields[internalSegmentGroup] ?: emptyMap()

        if (existingPayload.isEmpty() && statePayload.isEmpty()) return null

        val currentStatus = segmentGroupsCurrentStatus[internalSegmentGroup] ?: SegmentGroupStatus.PENDING

        return SegmentGroupPayloadResult(existingPayload, statePayload, currentStatus)
    }

    internal fun isGroupingKeyCompleted(segmentId: UUID, groupingKeys: List<Any>): Boolean {
        val internalSegmentGroup = InternalSegmentGroup(
            segmentId,
            groupingKeys,
        )

        val currentStatus = segmentGroupsCurrentStatus[internalSegmentGroup] ?: SegmentGroupStatus.PENDING

        return currentStatus == SegmentGroupStatus.ENTERED
    }

    internal fun setGroupingKeyMap(segmentId: UUID, groupingKeys: List<Any>, data: Map<String, Any?>, state: Map<String, Any> = emptyMap()) {
        val internalSegmentGroup = InternalSegmentGroup(
            segmentId,
            groupingKeys,
        )

        currentFields[internalSegmentGroup] = data
        currentStateFields[internalSegmentGroup] = state
    }

    internal fun setGroupingKeyStatus(segmentId: UUID, groupingKeys: List<Any>, status: SegmentGroupStatus) {
        val internalSegmentGroup = InternalSegmentGroup(
            segmentId,
            groupingKeys,
        )

        segmentGroupsCurrentStatus[internalSegmentGroup] = status
    }

}

private data class InternalSegmentGroup(
    val segmentId: UUID,
    val groupingKey: List<Any>,
) {
    companion object {
        fun from(segmentGroup: SegmentGroup): InternalSegmentGroup {
            return InternalSegmentGroup(
                segmentGroup.segment.id,
                segmentGroup.groupingKey,
            )
        }
    }
}

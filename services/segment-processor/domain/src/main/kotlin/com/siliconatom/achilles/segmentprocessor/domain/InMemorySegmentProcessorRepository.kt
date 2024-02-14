package com.siliconatom.achilles.segmentprocessor.domain

import java.util.UUID

class InMemorySegmentProcessorRepository: SegmentDataProcessorRepository {
    private val currentFields = mutableMapOf<InternalSegmentGroup, SegmentEventPayload>()
    private val currentStateFields = mutableMapOf<InternalSegmentGroup, SegmentStatePayload>()

    private val segmentGroupsCurrentStatus = mutableMapOf<InternalSegmentGroup, SegmentGroupCurrentStatus>()

    override fun progress(newFields: Map<SegmentGroup, SegmentEventPayload>, stateUpdates: Map<SegmentGroup, SegmentStatePayload>) {
        newFields.entries.forEach {
            val internalSegmentGroup = InternalSegmentGroup.from(it.key)

            val groupingCurrentFields = currentFields[internalSegmentGroup] ?: emptyMap()
            val groupingAllFields = groupingCurrentFields + it.value
            currentFields[internalSegmentGroup] = groupingAllFields

            segmentGroupsCurrentStatus.putIfAbsent(internalSegmentGroup, SegmentGroupCurrentStatus.PENDING)
        }

        stateUpdates.entries.forEach {
            val internalSegmentGroup = InternalSegmentGroup.from(it.key)

            val groupingCurrentStateFields = currentStateFields[internalSegmentGroup] ?: emptyMap()
            val groupingAllStateFields = groupingCurrentStateFields + it.value
            currentStateFields[internalSegmentGroup] = groupingAllStateFields

            segmentGroupsCurrentStatus.putIfAbsent(internalSegmentGroup, SegmentGroupCurrentStatus.PENDING)
        }
    }

    override fun saveEntry(fields: Map<SegmentGroup, SegmentEventPayload>) {
        fields.entries.forEach {
            val internalSegmentGroup = InternalSegmentGroup.from(it.key)

            val groupingCurrentFields = currentFields[internalSegmentGroup] ?: emptyMap()
            val groupingAllFields = groupingCurrentFields + it.value
            currentFields[internalSegmentGroup] = groupingAllFields

            segmentGroupsCurrentStatus[internalSegmentGroup] = SegmentGroupCurrentStatus.ENTERED
        }
    }

    override fun saveExit(fields: Map<SegmentGroup, SegmentEventPayload>) {
        fields.entries.forEach {
            val internalSegmentGroup = InternalSegmentGroup.from(it.key)

            val groupingCurrentFields = currentFields[internalSegmentGroup] ?: emptyMap()
            val groupingAllFields = groupingCurrentFields + it.value
            currentFields[internalSegmentGroup] = groupingAllFields

            segmentGroupsCurrentStatus[internalSegmentGroup] = SegmentGroupCurrentStatus.EXITED
        }
    }

    override fun batchLoad(segmentGroups: List<SegmentGroup>): Map<SegmentGroup, SegmentGroupPayloadResult> {
        val segmentGroupsResult = mutableMapOf<SegmentGroup, SegmentGroupPayloadResult>()
        segmentGroups.forEach { segmentGroup ->
            val internalSegmentGroup = InternalSegmentGroup.from(segmentGroup)

            val existingFields = currentFields[internalSegmentGroup] ?: emptyMap()
            val statePayload = currentStateFields[internalSegmentGroup] ?: emptyMap()
            segmentGroupsResult[segmentGroup] = SegmentGroupPayloadResult(existingFields, statePayload)
        }
        return segmentGroupsResult
    }

    internal fun getGroupingKeyMap(segmentId: UUID, groupingKeys: List<Any>): SegmentGroupPayloadResult? {
        val internalSegmentGroup = InternalSegmentGroup(
            segmentId,
            groupingKeys,
        )
        val existingPayload = currentFields[internalSegmentGroup] ?: emptyMap()
        val statePayload = currentStateFields[internalSegmentGroup] ?: emptyMap()

        if (existingPayload.isEmpty() && statePayload.isEmpty()) return null

        return SegmentGroupPayloadResult(existingPayload, statePayload)
    }

    internal fun isGroupingKeyCompleted(segmentId: UUID, groupingKeys: List<Any>): Boolean {
        val internalSegmentGroup = InternalSegmentGroup(
            segmentId,
            groupingKeys,
        )

        val currentStatus = segmentGroupsCurrentStatus[internalSegmentGroup] ?: SegmentGroupCurrentStatus.PENDING

        return currentStatus == SegmentGroupCurrentStatus.ENTERED
    }

    internal fun getGroupingKeyCurrentStatus(segmentId: UUID, groupingKeys: List<Any>): SegmentGroupCurrentStatus {
        val internalSegmentGroup = InternalSegmentGroup(
            segmentId,
            groupingKeys,
        )

        return segmentGroupsCurrentStatus[internalSegmentGroup] ?: SegmentGroupCurrentStatus.PENDING
    }

    internal fun setGroupingKeyMap(segmentId: UUID, groupingKeys: List<Any>, data: Map<String, Any?>, state: Map<String, Any> = emptyMap()) {
        val internalSegmentGroup = InternalSegmentGroup(
            segmentId,
            groupingKeys,
        )

        currentFields[internalSegmentGroup] = data
        currentStateFields[internalSegmentGroup] = state
    }

    internal fun setGroupingKeyStatus(segmentId: UUID, groupingKeys: List<Any>, status: SegmentGroupCurrentStatus) {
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

internal enum class SegmentGroupCurrentStatus {
    PENDING,
    ENTERED,
    EXITED,
}

package com.siliconatom.achilles.segmentprocessor.domain

import com.siliconatom.achilles.segment.domain.PassConstraintResultStateDelta
import com.siliconatom.achilles.segment.domain.Segment
import com.siliconatom.achilles.segment.domain.SegmentRMRepository

class CommandHandler(
    private val segmentDataProcessorRepository: SegmentDataProcessorRepository,
) {

    fun handle(command: BatchProcessEventsCommand) {
        val segment = command.segment

        val processableEvents = command.events.filter { event ->
            segment.isContractIdPartOfSegment(event.contractId.toString())
        }

        val segmentGroupingKeys = processableEvents.map { event ->
            segment.extractGroupingValuesFromEvent(event.payload)
        }.toSet()

        val existingSegmentData = segmentDataProcessorRepository.batchLoad(segment, segmentGroupingKeys).toMutableMap()

        val segmentGroupsToProgress = mutableMapOf<List<Any>, SegmentEventPayload>()
        val segmentGroupsToSaveEntry = mutableMapOf<List<Any>, SegmentEventPayload>()
        val segmentGroupsToSaveExit = mutableMapOf<List<Any>, SegmentEventPayload>()
        val segmentStateProgressedUpdates = mutableMapOf<List<Any>, SegmentStatePayload>()

        processableEvents.forEach { event ->
            val groupingKey = segment.extractGroupingValuesFromEvent(event.payload)

            val segmentData = existingSegmentData[groupingKey] ?: SegmentGroupPayloadResult.empty()

            val existingFields = segmentData.eventPayload.toMutableMap()

            val constraintValuesResult = segment.extractConstraintValuesFromEvent(event.contractId.toString(), event.payload, segmentData.statePayload)
            val matchedFields = constraintValuesResult.approvedFields.toMutableMap()
            val stateProgressedFields = constraintValuesResult.stateProgressedFields.toMutableMap()

            existingFields.keys.forEach { eventKey ->
                matchedFields.remove(eventKey)
            }

            constraintValuesResult.stateDeltaFields.entries
                .filter { it.value == PassConstraintResultStateDelta.EXITED }
                .forEach { existingFields.remove(it.key) }

            val allFields = existingFields + matchedFields


            var currentStatus = segmentData.currentStatus
            val passedConstraintIds = allFields.keys.map { it.substringBefore(".") }.toSet()
            val passesRulesEngine = segment.doesPassRulesConstraints(passedConstraintIds)
            if (passesRulesEngine) {
                if (currentStatus == SegmentGroupStatus.PENDING) {
                    currentStatus = SegmentGroupStatus.ENTERED
                    segmentGroupsToSaveEntry[groupingKey] = allFields
                }
            } else {
                if (currentStatus == SegmentGroupStatus.ENTERED) {
                    currentStatus = SegmentGroupStatus.EXITED
                    segmentGroupsToSaveExit[groupingKey] = allFields
                } else if (currentStatus == SegmentGroupStatus.PENDING) {
                    segmentGroupsToProgress[groupingKey] = allFields
                }
            }

            if (stateProgressedFields.isNotEmpty()) {
                segmentStateProgressedUpdates[groupingKey] = stateProgressedFields
            }

            existingSegmentData[groupingKey] = SegmentGroupPayloadResult(
                eventPayload = allFields,
                statePayload = stateProgressedFields,
                currentStatus,
            )
        }

        // this next bit is temporary - ideally the repository is updated to take segment and grouping key as separate fields
        // this should probably just be a single save call
        segmentDataProcessorRepository.saveEntry(segmentGroupsToSaveEntry.mapKeys { SegmentGroup(segment, it.key) })
        segmentDataProcessorRepository.saveExit(segmentGroupsToSaveExit.mapKeys { SegmentGroup(segment, it.key) })
        segmentDataProcessorRepository.progress(segmentGroupsToProgress.mapKeys { SegmentGroup(segment, it.key) }, segmentStateProgressedUpdates.mapKeys { SegmentGroup(segment, it.key) })
    }

    fun handle(command: ResetSegmentDataCommand) {
        segmentDataProcessorRepository.reset(command.segment)
    }

}

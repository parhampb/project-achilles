package com.siliconatom.achilles.segmentprocessor.domain

import com.siliconatom.achilles.segment.domain.PassConstraintResultStateDelta
import com.siliconatom.achilles.segment.domain.Segment

class CommandHandler(
    private val segmentDataProcessorRepository: SegmentDataProcessorRepository,
    private vararg val segments: Segment,
) {

    fun handle(command: ProcessEventCommand) {
        val segmentToGroupingMapping = mutableMapOf<Segment, List<Any>>()
        val segmentGroups = mutableListOf<SegmentGroup>()

        val segmentsAssignedToContract = segments.filter { it.isContractIdPartOfSegment(command.contractId.toString()) && it.isEventPartOfGroupingKeys(command.event) }
        segmentsAssignedToContract.forEach { segment ->
            val groupingKeys = segment.extractGroupingValuesFromEvent(command.event)
            segmentGroups.add(SegmentGroup(segment, groupingKeys))
            segmentToGroupingMapping[segment] = groupingKeys
        }

        val existingFieldsMap = segmentDataProcessorRepository.batchLoad(segmentGroups)

        val segmentGroupsToProgress = mutableMapOf<SegmentGroup, SegmentEventPayload>()
        val segmentGroupsToSaveEntry = mutableMapOf<SegmentGroup, SegmentEventPayload>()
        val segmentGroupsToSaveExit = mutableMapOf<SegmentGroup, SegmentEventPayload>()
        val segmentStateProgressedUpdates = mutableMapOf<SegmentGroup, SegmentStatePayload>()

        segmentsAssignedToContract.forEach {  segment ->
            val groupingKeys = segmentToGroupingMapping[segment]!!
            val segmentGroup = SegmentGroup(segment, groupingKeys)

            val existingFields = existingFieldsMap[segmentGroup]!!.eventPayload
            val stateFields = existingFieldsMap[segmentGroup]!!.statePayload

            if (segment.containsStatefulConstraints()) {
                val constraintValuesResult = segment.extractConstraintValuesFromEvent(command.contractId.toString(), command.event, stateFields)

                val matchedFields = constraintValuesResult.approvedFields
                    .mapKeys { "${command.contractId}.${it.key}" }
                    .toMutableMap()

                val stateProgressedFields = constraintValuesResult.stateProgressedFields
                    .mapKeys { "${command.contractId}.${it.key}" }
                    .toMutableMap()

                existingFields.keys.forEach { eventKey ->
                    matchedFields.remove(eventKey)
                }

                val exitedFields = constraintValuesResult.stateDeltaFields.entries
                    .filter { it.value == PassConstraintResultStateDelta.EXITED }

                val allFields = existingFields + matchedFields
                if (exitedFields.isNotEmpty()) {
                    segmentGroupsToSaveExit[segmentGroup] = allFields
                } else if (matchedFields.isNotEmpty()) {
                    if (segment.areConstraintsComplete(allFields)) {
                        segmentGroupsToSaveEntry[segmentGroup] = allFields
                    } else {
                        segmentGroupsToProgress[segmentGroup] = matchedFields
                    }
                }
                if (stateProgressedFields.isNotEmpty()) {
                    segmentStateProgressedUpdates[segmentGroup] = stateProgressedFields
                }
            } else {
                if (!segment.areConstraintsComplete(existingFields)) {
                    // TODO - this needs some additional unit tests since they are not caught on when they were being saved / progressed - probably an issue with what was being tested etc (things being finished or in progress state instead of just payload testing)
                    val constraintValuesResult = segment.extractConstraintValuesFromEvent(command.contractId.toString(), command.event, stateFields)
                    val matchedFields = constraintValuesResult.approvedFields
                        .mapKeys { "${command.contractId}.${it.key}" }
                        .toMutableMap()

                    val stateProgressedFields = constraintValuesResult.stateProgressedFields
                        .mapKeys { "${command.contractId}.${it.key}" }
                        .toMutableMap()

                    existingFields.keys.forEach { eventKey ->
                        matchedFields.remove(eventKey)
                        stateProgressedFields.remove(eventKey)
                    }

                    if (matchedFields.isNotEmpty()) {
                        val allFields = existingFields + matchedFields
                        if (segment.areConstraintsComplete(allFields)) {
                            segmentGroupsToSaveEntry[segmentGroup] = allFields
                        } else {
                            segmentGroupsToProgress[segmentGroup] = matchedFields
                        }
                    }
                    if (stateProgressedFields.isNotEmpty()) {
                        segmentStateProgressedUpdates[segmentGroup] = stateProgressedFields
                    }
                }
            }

        }

        segmentDataProcessorRepository.saveEntry(segmentGroupsToSaveEntry)
        segmentDataProcessorRepository.saveExit(segmentGroupsToSaveExit)
        segmentDataProcessorRepository.progress(segmentGroupsToProgress, segmentStateProgressedUpdates)
    }

}

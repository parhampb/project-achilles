package com.siliconatom.achilles.segmentprocessor.domain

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
        val segmentGroupsToSave = mutableMapOf<SegmentGroup, SegmentEventPayload>()

        segmentsAssignedToContract.forEach {  segment ->
            val groupingKeys = segmentToGroupingMapping[segment]!!
            val segmentGroup = SegmentGroup(segment, groupingKeys)

            val existingFields = existingFieldsMap[segmentGroup]!!

            if (!segment.areConstraintsComplete(existingFields)) {
                val matchedFields = segment.extractConstraintValuesFromEvent(command.contractId.toString(), command.event).toMutableMap()
                existingFields.keys.forEach { eventKey -> matchedFields.remove(eventKey) }

                if (matchedFields.isNotEmpty()) {
                    if (segment.areConstraintsComplete(existingFields)) {
                        segmentGroupsToProgress[segmentGroup] = matchedFields + existingFields
                    } else {
                        segmentGroupsToProgress[segmentGroup] = matchedFields
                    }
                }
            }

        }

        segmentDataProcessorRepository.save(segmentGroupsToSave)
        segmentDataProcessorRepository.progress(segmentGroupsToProgress)
    }

}

package com.siliconatom.achilles.segmentprocessor.domain

import com.siliconatom.achilles.segment.domain.Segment

class CommandHandler(
    private val segmentDataProcessorRepository: SegmentDataProcessorRepository,
    private vararg val segments: Segment,
) {

    fun handle(command: ProcessEventCommand) {
        val segmentGroups = mutableListOf<SegmentGroup>()

        val segmentsAssignedToContract = segments.filter { it.isContractIdPartOfSegment(command.contractId.toString()) && it.isEventPartOfGroupingKeys(command.event) }
        segmentsAssignedToContract.forEach { segment ->
            val groupingKeys = segment.extractGroupingValuesFromEvent(command.event)
            segmentGroups.add(SegmentGroup(segment, groupingKeys))
        }

        val existingFieldsMap = segmentDataProcessorRepository.batchLoad(segmentGroups)

        segmentsAssignedToContract.forEach {  segment ->
            existingFieldsMap.entries.forEach {
                val groupingKeys = it.key.groupingKey
                val existingFields = it.value
                if (!segment.areConstraintsComplete(existingFields)) {
                    val matchedFields = segment.extractConstraintValuesFromEvent(command.contractId.toString(), command.event).toMutableMap()
                    existingFields.keys.forEach { eventKey -> matchedFields.remove(eventKey) }

                    if (matchedFields.isNotEmpty()) {
                        if (segment.areConstraintsComplete(existingFields)) {
                            segmentDataProcessorRepository.save(segment, groupingKeys, matchedFields + existingFields)
                        } else {
                            segmentDataProcessorRepository.progress(segment, groupingKeys, matchedFields)
                        }
                    }
                }
            }
        }
    }

}

package com.siliconatom.achilles.segmentprocessor.domain

import com.siliconatom.achilles.segment.domain.Segment

class CommandHandler(
    private val segmentDataProcessorRepository: SegmentDataProcessorRepository,
    private vararg val segments: Segment,
) {

    fun handle(command: ProcessEventCommand) {
        segments.forEach { segment ->
            if (segment.isContractIdPartOfSegment(command.contractId.toString()) && segment.isEventPartOfGroupingKeys(command.event)) {
                val groupingKeys = segment.extractGroupingValuesFromEvent(command.event)

                val existingFields = segmentDataProcessorRepository.load(segment, groupingKeys)

                if (!segment.areConstraintsComplete(existingFields)) {
                    val matchedFields = segment.extractConstraintValuesFromEvent(command.contractId.toString(), command.event).toMutableMap()
                    existingFields.keys.forEach { matchedFields.remove(it) }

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

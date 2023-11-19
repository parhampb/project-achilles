package com.siliconatom.achilles.segmentprocessor.domain

import com.siliconatom.achilles.segment.domain.SegmentConfiguration

class CommandHandler(
    private val segmentDataProcessorRepository: SegmentDataProcessorRepository,
    private vararg val segments: SegmentConfiguration,
) {

    fun handle(command: ProcessEventCommand) {
        segments.forEach { segment ->
            if (segment.isGroupingKeysPartOfEvent(command.event)) {
                val groupingKeys = segment.getGroupingValuesFromEvent(command.event)

                val existingFields = segmentDataProcessorRepository.load(segment.id, groupingKeys)

                if (!segment.areConstraintsMet(existingFields)) {
                    val matchedFields = segment.contractFieldMatchesSegmentConstraints(command.contractId.toString(), command.event).toMutableMap()
                    existingFields.keys.forEach { matchedFields.remove(it) }

                    if (segment.areConstraintsMet(existingFields)) {
                        segmentDataProcessorRepository.save(segment.id, groupingKeys, matchedFields + existingFields)
                    } else {
                        segmentDataProcessorRepository.progress(segment.id, groupingKeys, matchedFields)
                    }
                }
            }
        }
    }

}

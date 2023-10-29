package com.siliconatom.achilles.segment.domain

import com.siliconatom.achilles.common.MetadataCommand
import com.siliconatom.achilles.eventstore.api.StandardMetadata
import java.util.*

data class CreateSegmentCommand(
    val name: String,
    val description: String,
): MetadataCommand {
    override val metadata: MutableMap<String, Any> = mutableMapOf()

    init {
        require(name.isNotBlank()) { "name cannot be blank" }
    }

    fun setSubject(sub: String) {
        metadata[StandardMetadata.subject] = sub
    }
}

data class SetSegmentGroupingKeysCommand(
    val segmentId: UUID,
    val groupingKeys: List<SegmentGroupingKey>,
): MetadataCommand {
    override val metadata: MutableMap<String, Any> = mutableMapOf()

    init {
        require(groupingKeys.isNotEmpty()) { "groupingKeys cannot be empty" }
    }

    fun setSubject(sub: String) {
        metadata[StandardMetadata.subject] = sub
    }
}

data class UpdateSegmentConstraintsCommand(
    val segmentId: UUID,
    val addedConstraints: List<SegmentConstraint>,
    val removedConstraints: List<SegmentConstraint>,
): MetadataCommand {
    override val metadata: MutableMap<String, Any> = mutableMapOf()

    init {
        require(addedConstraints.isNotEmpty() || removedConstraints.isNotEmpty()) { "addedConstraints or removedConstraints must be populated" }
    }

    fun setSubject(sub: String) {
        metadata[StandardMetadata.subject] = sub
    }
}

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

data class AddSegmentConstraintsCommand(
    val segmentId: UUID,
    val addedConstraints: List<SegmentConstraint>,
): MetadataCommand {
    override val metadata: MutableMap<String, Any> = mutableMapOf()

    init {
        require(addedConstraints.isNotEmpty()) { "addedConstraints must be populated" }
    }

    fun setSubject(sub: String) {
        metadata[StandardMetadata.subject] = sub
    }
}

data class SetConstraintRulesEngineCommand(
    val segmentId: UUID,
    val rules: List<ConstraintRule>,
): MetadataCommand {
    override val metadata: MutableMap<String, Any> = mutableMapOf()

    init {
        require(rules.isNotEmpty()) { "rules must be a non empty list" }
    }

    fun setSubject(sub: String) {
        metadata[StandardMetadata.subject] = sub
    }
}

data class ResetSegmentDataCommand(
    val segmentId: UUID,
): MetadataCommand {
    override val metadata: MutableMap<String, Any> = mutableMapOf()

    fun setSubject(sub: String) {
        metadata[StandardMetadata.subject] = sub
    }
}

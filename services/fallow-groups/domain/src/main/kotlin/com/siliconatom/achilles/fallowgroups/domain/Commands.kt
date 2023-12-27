package com.siliconatom.achilles.fallowgroups.domain

import com.siliconatom.achilles.common.MetadataCommand
import java.util.UUID

data class CreateFallowGroupCommand(
    val name: String,
    val description: String,
    val segmentId: UUID,
): MetadataCommand {
    override val metadata: MutableMap<String, Any> = mutableMapOf()

    init {
        require(name.isNotBlank()) { "name must be a non blank string" }
    }
}

data class SetInclusionPercentageCommand(
    val fallowGroupId: UUID,
    val percentageInclusion: UInt,
    val randomSeed: Long,
): MetadataCommand {
    override val metadata: MutableMap<String, Any> = mutableMapOf()

    init {
        require(percentageInclusion > 0u) { "percentageInclusion must be greater than 0" }
    }

}

data class AddToFallowGroupCommand(
    val fallowGroupId: UUID,
    val segmentId: UUID,
    val groupingKeys: List<Any>
): MetadataCommand {
    override val metadata: MutableMap<String, Any> = mutableMapOf()

    init {
        require(groupingKeys.isNotEmpty()) { "groupingKeys must be a non empty list" }
    }

}

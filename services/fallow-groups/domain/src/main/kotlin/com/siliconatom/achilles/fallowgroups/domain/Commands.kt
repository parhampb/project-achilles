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

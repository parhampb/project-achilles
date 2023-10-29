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

package com.siliconatom.achilles.dataingest.domain

import com.siliconatom.achilles.common.MetadataCommand
import com.siliconatom.achilles.eventstore.api.StandardMetadata

data class IngestDataCommand(
    val contractId: String,
    val event: Map<String, Any>,
): MetadataCommand {
    override val metadata: MutableMap<String, Any> = mutableMapOf()

    init {
        require(contractId.isNotBlank()) { "contractId cannot be blank" }
    }

    fun setSubject(sub: String) {
        metadata[StandardMetadata.subject] = sub
    }
}

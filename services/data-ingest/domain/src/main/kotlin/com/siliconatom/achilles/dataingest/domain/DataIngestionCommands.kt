package com.siliconatom.achilles.dataingest.domain

import com.siliconatom.achilles.common.MetadataCommand
import com.siliconatom.achilles.eventstore.api.StandardMetadata
import java.util.UUID

data class IngestDataCommand(
    val contractId: UUID,
    val event: Map<String, Any>,
): MetadataCommand {
    override val metadata: MutableMap<String, Any> = mutableMapOf()

    fun setSubject(sub: String) {
        metadata[StandardMetadata.subject] = sub
    }
}

data class IngestComputedDataCommand(
    val computedContractId: UUID,
    val value: Any,
): MetadataCommand {
    override val metadata: MutableMap<String, Any> = mutableMapOf()

    fun setSubject(sub: String) {
        metadata[StandardMetadata.subject] = sub
    }
}

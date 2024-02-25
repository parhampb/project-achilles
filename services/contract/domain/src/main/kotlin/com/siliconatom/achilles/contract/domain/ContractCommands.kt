package com.siliconatom.achilles.contract.domain

import com.siliconatom.achilles.common.MetadataCommand
import com.siliconatom.achilles.eventstore.api.StandardMetadata
import java.util.UUID

data class CreateContractCommand(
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

data class ContractFieldsUpdatedCommand(
    val contractId: UUID,
    val addedFields: Set<ContractField>,
    val removedFields: Set<String>,
    val renamedFields: Map<String, String>,
): MetadataCommand {
    override val metadata: MutableMap<String, Any> = mutableMapOf()

    fun setSubject(sub: String) {
        metadata[StandardMetadata.subject] = sub
    }
}

data class CreateComputedContractFieldCommand(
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

data class AssignComputedContractFieldsCommand(
    val computedContractFieldId: UUID,
    val fields: Set<ComputedContractField>,
): MetadataCommand {
    override val metadata: MutableMap<String, Any> = mutableMapOf()

    init {
        require(fields.isNotEmpty()) { "fields cannot be empty" }
    }

    fun setSubject(sub: String) {
        metadata[StandardMetadata.subject] = sub
    }
}

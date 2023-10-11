package com.siliconatom.achilles.domain.contract

import com.siliconatom.achilles.common.MetadataCommand
import com.siliconatom.achilles.eventstore.api.StandardMetadata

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
    val contractId: String,
    val addedFields: Set<ContractField>,
    val removedFields: Set<String>,
    val renamedFields: Map<String, String>,
): MetadataCommand {
    override val metadata: MutableMap<String, Any> = mutableMapOf()

    init {
        require(contractId.isNotBlank()) { "contractId cannot be blank" }
        require(addedFields.isNotEmpty() || removedFields.isNotEmpty() || renamedFields.isNotEmpty()) {
            "at-least one of addedFields, removedFields or renamedFields must be non empty"
        }
    }

    fun setSubject(sub: String) {
        metadata[StandardMetadata.subject] = sub
    }
}

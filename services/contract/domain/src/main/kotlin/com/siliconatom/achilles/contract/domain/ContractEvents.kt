package com.siliconatom.achilles.contract.domain

import kotlinx.serialization.Serializable

const val CONTRACT_STREAM = "CONTRACT"

enum class ContractEvents {
    CREATE_CONTRACT_EVENT,
    CONTRACT_FIELDS_ADDED_EVENT,
    CONTRACT_FIELDS_REMOVED_EVENT,
    CONTRACT_FIELDS_RENAMED_EVENT,
}

@Serializable
data class ContractCreatedEvent(
    val name: String,
    val description: String,
)

@Serializable
data class ContractFieldsRemovedEvent(
    val fields: Set<ContractField>,
)

@Serializable
data class ContractFieldsAddedEvent(
    val fields: Set<ContractField>,
)

@Serializable
data class ContractFieldsRenamedEvent(
    val fields: Set<RenamedField>,
)

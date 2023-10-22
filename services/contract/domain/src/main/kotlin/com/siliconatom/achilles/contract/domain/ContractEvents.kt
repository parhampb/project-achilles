package com.siliconatom.achilles.contract.domain

const val CONTRACT_STREAM = "CONTRACT"

enum class ContractEvents {
    CREATE_CONTRACT_EVENT,
    CONTRACT_FIELDS_ADDED_EVENT,
    CONTRACT_FIELDS_REMOVED_EVENT,
    CONTRACT_FIELDS_RENAMED_EVENT,
}

data class ContractCreatedEvent(
    val name: String,
    val description: String,
)

data class ContractFieldsRemovedEvent(
    val fields: Set<ContractField>,
)

data class ContractFieldsAddedEvent(
    val fields: Set<ContractField>,
)

data class ContractFieldsRenamedEvent(
    val fields: Set<RenamedField>,
)

package com.siliconatom.achilles.contract.domain

import kotlinx.serialization.Serializable

enum class ContractFieldType {
    STRING,
    INTEGER,
    DECIMAL,
}

@Serializable
data class ContractField(
    val name: String,
    val type: ContractFieldType,
)

@Serializable
data class RenamedField(
    val from: ContractField,
    val to: ContractField,
)

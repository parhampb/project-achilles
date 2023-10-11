package com.siliconatom.achilles.domain.contract

enum class ContractFieldType {
    STRING,
    INTEGER,
    DECIMAL,
}

data class ContractField(
    val name: String,
    val type: ContractFieldType,
)

data class RenamedField(
    val from: ContractField,
    val to: ContractField,
)

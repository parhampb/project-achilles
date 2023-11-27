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
) {
    fun validate(value: Any?) {
        when (type) {
            ContractFieldType.STRING -> {
                if (value !is String) {
                    throw IllegalArgumentException()
                }
            }
            ContractFieldType.INTEGER -> {
                if (value !is Long) {
                    throw IllegalArgumentException()
                }
            }
            ContractFieldType.DECIMAL -> {
                if (value !is Double) {
                    throw IllegalArgumentException()
                }
            }
        }
    }
}

@Serializable
data class RenamedField(
    val from: ContractField,
    val to: ContractField,
)

package com.siliconatom.achilles.contract.domain

import kotlinx.serialization.Serializable
import java.util.UUID

enum class ContractFieldType {
    STRING,
    INTEGER,
    DECIMAL,
    BOOLEAN,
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
            ContractFieldType.BOOLEAN -> {
                if (value !is Boolean) {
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

@Serializable
data class ComputedContractField(
    val contractId: String,
    val field: ContractField,
    val priority: UShort,
)

data class MappedComputedContractField(
    val computedContractFieldId: UUID,
    val contractId: UUID,
    val field: ContractField,
    val priority: UShort,
)

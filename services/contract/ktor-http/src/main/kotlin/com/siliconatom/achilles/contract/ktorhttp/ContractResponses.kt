package com.siliconatom.achilles.contract.ktorhttp

import com.siliconatom.achilles.contract.domain.Contract
import com.siliconatom.achilles.contract.domain.ContractField
import kotlinx.serialization.Serializable

@Serializable
data class ContractCreatedResponse(
    val contractId: String,
)

@Serializable
data class ContractModelResponse(
    val contractId: String,
    val name: String,
    val description: String,
    val fields: Set<ContractField>,
) {
    companion object {
        fun from(contract: Contract): ContractModelResponse {
            return ContractModelResponse(
                contract.id.toString(),
                contract.name,
                contract.description,
                contract.fields,
            )
        }
    }
}

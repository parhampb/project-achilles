package com.siliconatom.achilles.contract.ktorhttp

import com.siliconatom.achilles.contract.domain.ComputedContractField
import com.siliconatom.achilles.contract.domain.ContractComputedFields
import kotlinx.serialization.Serializable

@Serializable
data class ComputedContractFieldCreatedResponse(
    val computedContractFieldId: String,
)

@Serializable
data class ContractComputedFieldsModelResponse(
    val contractComputedFieldsId: String,
    val name: String,
    val description: String,
    val mappedFields: Set<ComputedContractField>,
) {
    companion object {
        fun from(contractComputedFields: ContractComputedFields): ContractComputedFieldsModelResponse {
            return ContractComputedFieldsModelResponse(
                contractComputedFields.id.toString(),
                contractComputedFields.name,
                contractComputedFields.description,
                contractComputedFields.mappedFields,
            )
        }
    }
}

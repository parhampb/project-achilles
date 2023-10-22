package com.siliconatom.achilles.contract.ktorhttp

import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.contract.domain.ContractFieldsUpdatedCommand
import com.siliconatom.achilles.contract.domain.CreateContractCommand
import kotlinx.serialization.Serializable
import java.util.*

@Serializable
data class CreateContractRequest(
    val name: String,
    val description: String,
) {
    fun toCommand() = CreateContractCommand(name, description)
}

@Serializable
data class UpdateContractFieldsRequest(
    val addedFields: Set<ContractField>,
    val removedFields: Set<String>,
    val renamedFields: Map<String, String>,
) {
    fun toCommand(contractId: UUID) = ContractFieldsUpdatedCommand(
        contractId,
        addedFields,
        removedFields,
        renamedFields,
    )
}

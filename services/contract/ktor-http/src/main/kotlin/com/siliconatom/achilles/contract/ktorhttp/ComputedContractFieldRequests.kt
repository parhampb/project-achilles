package com.siliconatom.achilles.contract.ktorhttp

import com.siliconatom.achilles.contract.domain.*
import kotlinx.serialization.Serializable
import java.util.*

@Serializable
data class CreateComputedContractFieldRequest(
    val name: String,
    val description: String,
) {
    fun toCommand() = CreateComputedContractFieldCommand(name, description)
}

@Serializable
data class AssignComputedContractFieldsRequest(
    val assignedFields: Set<ComputedContractField>,
) {
    fun toCommand(computedContractFieldId: UUID) = AssignComputedContractFieldsCommand(
        computedContractFieldId,
        assignedFields,
    )
}

package com.siliconatom.achilles.contract.domain

import java.util.UUID

data class Contract(
    val id: UUID,
    val name: String,
    val description: String,
    val fields: Set<ContractField>,
)

data class ContractComputedFields(
    val id: UUID,
    val name: String,
    val description: String,
    val mappedFields: Set<ComputedContractField>,
)

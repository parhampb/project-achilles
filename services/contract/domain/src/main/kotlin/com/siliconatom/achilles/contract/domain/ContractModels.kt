package com.siliconatom.achilles.contract.domain

import java.util.UUID

data class Contract(
    val id: UUID,
    val name: String,
    val description: String,
    val fields: Set<ContractField>,
)

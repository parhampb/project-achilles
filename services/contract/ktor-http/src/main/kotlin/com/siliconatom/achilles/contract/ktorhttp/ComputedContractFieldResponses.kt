package com.siliconatom.achilles.contract.ktorhttp

import kotlinx.serialization.Serializable

@Serializable
data class ComputedContractFieldCreatedResponse(
    val computedContractFieldId: String,
)

package com.siliconatom.achilles.dataingest.domain

data class ContractEvent(
    val contractId: String,
    val event: Map<String, Any>,
)

package com.siliconatom.achilles.domain.dataingest

data class ContractEvent(
    val contractId: String,
    val event: Map<String, Any>,
)

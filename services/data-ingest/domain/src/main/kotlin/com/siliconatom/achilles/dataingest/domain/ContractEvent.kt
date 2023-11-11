package com.siliconatom.achilles.dataingest.domain

import java.util.UUID

data class ContractEvent(
    val contractId: UUID,
    val event: Map<String, Any>,
)

data class EnclosedContractEvent<T>(
    val contractId: UUID,
    val event: Map<String, Any>,
    val bookmark: DataIngestionBookmark<T>,
    val metadata: Map<String, Any>,
)

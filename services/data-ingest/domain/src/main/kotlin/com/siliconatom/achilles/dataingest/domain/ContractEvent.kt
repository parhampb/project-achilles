package com.siliconatom.achilles.dataingest.domain

import java.util.UUID

data class ContractEvent(
    val contractId: UUID,
    val event: Map<String, Any>,
)

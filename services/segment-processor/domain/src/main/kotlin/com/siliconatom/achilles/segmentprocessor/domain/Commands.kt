package com.siliconatom.achilles.segmentprocessor.domain

import java.util.UUID

data class ProcessEventCommand(
    val contractId: UUID,
    val event: Map<String, Any>,
)

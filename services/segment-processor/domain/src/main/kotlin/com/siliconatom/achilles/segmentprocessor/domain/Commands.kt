package com.siliconatom.achilles.segmentprocessor.domain

import com.siliconatom.achilles.segment.domain.Segment
import java.util.UUID

data class ProcessEventCommand(
    val contractId: UUID,
    val event: Map<String, Any>,
)

data class BatchProcessEventsCommand(
    val segment: Segment,
    val events: List<ContractEventPayload>,
)

package com.siliconatom.achilles.segmentprocessor.domain

import com.siliconatom.achilles.segment.domain.Segment

data class BatchProcessEventsCommand(
    val segment: Segment,
    val events: List<ContractEventPayload>,
)

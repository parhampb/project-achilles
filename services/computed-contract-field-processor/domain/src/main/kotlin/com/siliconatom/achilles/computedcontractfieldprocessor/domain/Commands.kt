package com.siliconatom.achilles.computedcontractfieldprocessor.domain

import java.util.*

data class ProcessEventCommand(
    val contractId: UUID,
    val event: Map<String, Any>,
)

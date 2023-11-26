package com.siliconatom.achilles.contract.domain

import java.util.UUID

data class GetContractQuery(
    val contractId: UUID,
)
package com.siliconatom.achilles.contract.domain

import java.util.UUID

data class GetContractQuery(
    val contractId: UUID,
)

data class ListContractQuery(
    val page: UInt,
    val pageSize: UInt,
) {
    init {
        require(page > 0u) { "page must be a non zero positive number" }
        require(pageSize > 0u) { "pageSize must be  non zero positive number" }
    }
}

data class GetComputedContractFieldsQuery(
    val computedContractFieldId: UUID,
)

data class ListContractComputedFieldsQuery(
    val page: UInt,
    val pageSize: UInt,
) {
    init {
        require(page > 0u) { "page must be a non zero positive number" }
        require(pageSize > 0u) { "pageSize must be  non zero positive number" }
    }
}

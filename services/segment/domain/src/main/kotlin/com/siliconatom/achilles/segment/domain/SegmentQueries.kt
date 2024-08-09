package com.siliconatom.achilles.segment.domain

import java.util.UUID

data class ListSegmentsQuery(
    val page: UInt,
    val pageSize: UInt,
) {
    init {
        require(page > 0u) { "page must be a non zero positive number" }
        require(pageSize > 0u) { "pageSize must be  non zero positive number" }
    }
}

data class GetSegmentQuery(
    val segmentId: UUID,
)

package com.siliconatom.achilles.segment.ktorhttp

import kotlinx.serialization.Serializable

@Serializable
data class CreateSegmentResponse(
    val segmentId: String,
)
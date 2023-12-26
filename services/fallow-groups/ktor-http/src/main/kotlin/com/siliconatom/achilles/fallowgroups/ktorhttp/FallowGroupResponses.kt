package com.siliconatom.achilles.fallowgroups.ktorhttp

import kotlinx.serialization.Serializable

@Serializable
data class CreateFallowGroupResponse(
    val segmentId: String,
)

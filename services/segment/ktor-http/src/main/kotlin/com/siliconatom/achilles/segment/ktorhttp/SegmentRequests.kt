package com.siliconatom.achilles.segment.ktorhttp

import com.siliconatom.achilles.segment.domain.*
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class CreateSegmentRequest(
    val name: String,
    val description: String,
) {
    fun toCommand() = CreateSegmentCommand(name, description)
}


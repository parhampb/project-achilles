package com.siliconatom.achilles.segment.domain

import kotlinx.serialization.Serializable

const val SEGMENT_STREAM = "SEGMENT"

enum class SegmentEvents {
    CREATE_SEGMENT_EVENT,

}

@Serializable
data class SegmentCreatedEvent(
    val name: String,
    val description: String,
)



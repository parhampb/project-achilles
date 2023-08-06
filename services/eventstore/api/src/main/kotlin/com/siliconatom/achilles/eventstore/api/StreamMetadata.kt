package com.siliconatom.achilles.eventstore.api

const val STREAM_METADATA_NO_LAST_EVENT_TYPE = "N/A"
data class StreamMetadata(
    val streamType: String,
    val streamId: String,
    val version: UInt,
    val lastEventType: String,
)

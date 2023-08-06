package com.siliconatom.achilles.eventstore.api

data class StreamEnclosedEnvelope<T>(
    val streamType: String,
    val streamId: String,
    val bookmarkedEventEnvelope: BookmarkedEventEnvelope<T>,
) {
    init {
        require(streamType.isNotBlank()) { "streamType must be a non blank string" }
        require(streamId.isNotBlank()) { "streamId must be a non blank string" }
    }
}

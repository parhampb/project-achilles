package com.siliconatom.achilles.eventstore.api

data class StreamEnclosedEnvelope(
    val streamType: String,
    val streamId: String,
    val bookmarkedEventEnvelope: BookmarkedEventEnvelope,
) {
    init {
        require(streamType.isNotBlank()) { "streamType must be a non blank string" }
        require(streamId.isNotBlank()) { "streamId must be a non blank string" }
    }
}

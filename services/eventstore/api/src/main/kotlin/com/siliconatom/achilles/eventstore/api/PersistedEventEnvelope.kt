package com.siliconatom.achilles.eventstore.api

data class PersistedEventEnvelope<B>(
    private val bookmark: Bookmark<B>,
    private val eventType: String,
    private val version: UInt,
    private val payload: Any,
    private val eventMetadata: MutableMap<String, Any>? = null,
): BookmarkedEventEnvelope<B> {

    private val metadata: MutableMap<String, Any>

    init {
        require (eventType.isNotBlank()) { "eventType must be a non blank string" }

        metadata = eventMetadata ?: mutableMapOf()
    }
    override fun getType() = eventType

    override fun getVersion() = version

    override fun getMetadata() = metadata

    @Suppress("UNCHECKED_CAST")
    override fun <T> getMetadata(key: String) = metadata[key] as T?

    @Suppress("UNCHECKED_CAST")
    override fun <T> getPayload() = payload as T

    override fun getBookmark(): Bookmark<B> = bookmark
}

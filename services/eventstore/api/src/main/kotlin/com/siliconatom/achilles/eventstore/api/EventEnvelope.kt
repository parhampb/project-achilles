package com.siliconatom.achilles.eventstore.api

interface EventEnvelope {
    fun getType(): String
    fun getVersion(): UInt
    fun getMetadata(): MutableMap<String, Any>
    fun <T> getMetadata(key: String): T?
    fun <T> getPayload(): T
}

interface BookmarkedEventEnvelope: EventEnvelope {
    fun getBookmark(): Bookmark
}

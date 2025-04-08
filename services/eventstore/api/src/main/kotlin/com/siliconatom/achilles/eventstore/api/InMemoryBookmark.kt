package com.siliconatom.achilles.eventstore.api

internal const val IN_MEMORY_BOOKMARK_POSITION = "position"

data class InMemoryBookmark(
    val position: Long,
): Bookmark() {

    override fun get(): Map<String, Any> = mapOf(
        IN_MEMORY_BOOKMARK_POSITION to position
    )
}

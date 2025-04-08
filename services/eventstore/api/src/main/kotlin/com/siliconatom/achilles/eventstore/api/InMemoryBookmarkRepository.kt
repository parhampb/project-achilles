package com.siliconatom.achilles.eventstore.api

class InMemoryBookmarkRepository: BookmarkRepository {

    private val store = mutableMapOf<String, InMemoryBookmark>()

    override fun load(processName: String): Bookmark {
        return store[processName] ?: InMemoryBookmark(0)
    }

    override fun save(processName: String, bookmark: Bookmark) {
        if (bookmark !is InMemoryBookmark) throw BookmarkNotSupportedException(bookmark)

        store[processName] = bookmark
    }
}
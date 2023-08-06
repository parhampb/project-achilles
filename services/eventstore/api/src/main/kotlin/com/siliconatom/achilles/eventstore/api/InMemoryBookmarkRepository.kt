package com.siliconatom.achilles.eventstore.api

class InMemoryBookmarkRepository: BookmarkRepository<Int> {

    private val store = mutableMapOf<String, Int>()

    override fun load(processName: String): Bookmark<Int> {
        return InMemoryBookmark(store[processName] ?: 0)
    }

    override fun save(processName: String, bookmark: Bookmark<Int>) {
        store[processName] = bookmark.get()
    }
}
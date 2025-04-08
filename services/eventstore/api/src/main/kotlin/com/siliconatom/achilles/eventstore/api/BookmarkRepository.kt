package com.siliconatom.achilles.eventstore.api

interface BookmarkRepository {
    fun load(processName: String): Bookmark
    fun save(processName: String, bookmark: Bookmark)
}

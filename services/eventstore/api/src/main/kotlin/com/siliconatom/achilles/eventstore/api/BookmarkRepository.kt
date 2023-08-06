package com.siliconatom.achilles.eventstore.api

interface BookmarkRepository<T> {
    fun load(processName: String): Bookmark<T>
    fun save(processName: String, bookmark: Bookmark<T>)
}

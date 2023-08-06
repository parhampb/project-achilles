package com.siliconatom.achilles.eventstore.api

interface Bookmark<T> {
    fun get(): T
}

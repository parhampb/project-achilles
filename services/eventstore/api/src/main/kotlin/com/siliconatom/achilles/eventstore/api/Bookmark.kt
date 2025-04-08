package com.siliconatom.achilles.eventstore.api

abstract class Bookmark {
    abstract fun get(): Map<String, Any>
}

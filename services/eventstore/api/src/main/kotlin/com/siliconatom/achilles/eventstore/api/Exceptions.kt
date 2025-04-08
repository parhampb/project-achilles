package com.siliconatom.achilles.eventstore.api

class DuplicateVersionException(message: String, cause: Throwable): IllegalStateException(message, cause)

class BookmarkNotSupportedException(bookmark: Bookmark): IllegalStateException("bookmark type[${bookmark::class}] not supported")

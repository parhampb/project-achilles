package com.siliconatom.achilles.eventstore.api

interface Reader<T> {
    fun readStream(streamType: String, streamId: String): Iterable<BookmarkedEventEnvelope<T>>
    fun readStreamMetadata(streamType: String, streamId: String): StreamMetadata
    fun fromBookmark(bookmark: Bookmark<T>): Iterable<StreamEnclosedEnvelope<T>>
    fun streamFrom(bookmark: Bookmark<T>, delayFunction: DelayFunction = StandardDelayFunction.delay): Iterable<StreamEnclosedEnvelope<T>>
}

interface BatchReader<T> {
    fun batchReadStream(streamType: String, bookmark: Bookmark<T>, limit: UInt): List<StreamEnclosedEnvelope<T>>
}

interface Writer<T> {
    fun append(streamType: String, streamId: String, events: List<EventEnvelope>)
}

interface EventStore<T>: Reader<T>, Writer<T>

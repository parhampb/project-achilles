package com.siliconatom.achilles.eventstore.api

interface Reader {
    fun readStream(streamType: String, streamId: String): Iterable<BookmarkedEventEnvelope>
    fun readStreamMetadata(streamType: String, streamId: String): StreamMetadata
    fun fromBookmark(bookmark: Bookmark): Iterable<StreamEnclosedEnvelope>
    fun streamFrom(bookmark: Bookmark, delayFunction: DelayFunction = StandardDelayFunction.delay): Iterable<StreamEnclosedEnvelope>
}

interface BatchReader {
    fun batchReadStream(streamType: String, bookmark: Bookmark, limit: UInt): List<StreamEnclosedEnvelope>
}

interface Writer {
    fun append(streamType: String, streamId: String, events: List<EventEnvelope>)
}

interface EventStore: Reader, Writer

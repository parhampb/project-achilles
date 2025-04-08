package com.siliconatom.achilles.eventstore.api

import org.jetbrains.annotations.TestOnly

class InMemoryEventStore: EventStore, BatchReader {

    private var position: Long = 0
    private val events = mutableListOf<StreamEnclosedEnvelope>()

    override fun readStream(streamType: String, streamId: String): Iterable<BookmarkedEventEnvelope> {
        return events.filter { it.streamType == streamType && it.streamId == streamId }.map { it.bookmarkedEventEnvelope }
    }

    override fun readStreamMetadata(streamType: String, streamId: String): StreamMetadata {
        return events.lastOrNull { it.streamType == streamType && it.streamId == streamId }
            ?.let { StreamMetadata(streamType, streamId, it.bookmarkedEventEnvelope.getVersion(), it.bookmarkedEventEnvelope.getType()) }
            ?: StreamMetadata(streamType, streamId, version = 0u, lastEventType = STREAM_METADATA_NO_LAST_EVENT_TYPE)
    }

    override fun fromBookmark(bookmark: Bookmark): Iterable<StreamEnclosedEnvelope> {
        if (bookmark !is InMemoryBookmark) throw BookmarkNotSupportedException(bookmark)

        return events.filter { (it.bookmarkedEventEnvelope.getBookmark() as InMemoryBookmark).position > bookmark.position }
    }

    override fun streamFrom(bookmark: Bookmark, delayFunction: DelayFunction): Iterable<StreamEnclosedEnvelope> {
        return EventIterable(this::readPageEvents, bookmark, 1000, delayFunction)
    }

    override fun append(streamType: String, streamId: String, events: List<EventEnvelope>) {
        events.forEach {
            val bookmarked = PersistedEventEnvelope(
                InMemoryBookmark(++position),
                it.getType(),
                it.getVersion(),
                it.getPayload(),
                it.getMetadata(),
            )
            this.events.add(StreamEnclosedEnvelope(streamType, streamId, bookmarked))
        }
    }

    override fun batchReadStream(streamType: String, bookmark: Bookmark, limit: UInt): List<StreamEnclosedEnvelope> {
        if (bookmark !is InMemoryBookmark) throw BookmarkNotSupportedException(bookmark)

        return events.filter { (it.bookmarkedEventEnvelope.getBookmark() as InMemoryBookmark).position > bookmark.position }
            .filter { it.streamType == streamType }
            .take(limit.toInt())
    }

    private fun readPageEvents(bookmark: Bookmark, limit: Int): List<StreamEnclosedEnvelope> {
        if (bookmark !is InMemoryBookmark) throw BookmarkNotSupportedException(bookmark)

        return events.stream()
            .skip(bookmark.position)
            .limit(limit.toLong())
            .toList()
    }

    @TestOnly
    fun getAllEvents(): List<StreamEnclosedEnvelope> = events.toList()

    @TestOnly
    fun getAllPayloads(): List<Any> = events.map { it.bookmarkedEventEnvelope.getPayload() as Any }

}

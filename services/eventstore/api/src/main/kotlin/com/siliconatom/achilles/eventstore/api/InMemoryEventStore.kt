package com.siliconatom.achilles.eventstore.api

import org.jetbrains.annotations.TestOnly

class InMemoryEventStore: EventStore<Int>, BatchReader<Int> {

    private var position = 0
    private val events = mutableListOf<StreamEnclosedEnvelope<Int>>()

    override fun readStream(streamType: String, streamId: String): Iterable<BookmarkedEventEnvelope<Int>> {
        return events.filter { it.streamType == streamType && it.streamId == streamId }.map { it.bookmarkedEventEnvelope }
    }

    override fun readStreamMetadata(streamType: String, streamId: String): StreamMetadata {
        return events.lastOrNull { it.streamType == streamType && it.streamId == streamId }
            ?.let { StreamMetadata(streamType, streamId, it.bookmarkedEventEnvelope.getVersion(), it.bookmarkedEventEnvelope.getType()) }
            ?: StreamMetadata(streamType, streamId, version = 0u, lastEventType = STREAM_METADATA_NO_LAST_EVENT_TYPE)
    }

    override fun fromBookmark(bookmark: Bookmark<Int>): Iterable<StreamEnclosedEnvelope<Int>> {
        return events.filter { it.bookmarkedEventEnvelope.getBookmark().get() > bookmark.get() }
    }

    override fun streamFrom(bookmark: Bookmark<Int>, delayFunction: DelayFunction): Iterable<StreamEnclosedEnvelope<Int>> {
        return EventIterable(this::readPageEvents, bookmark.get(), 1000, delayFunction)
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

    override fun batchReadStream(streamType: String, bookmark: Bookmark<Int>, limit: UInt): List<StreamEnclosedEnvelope<Int>> {
        return events.filter { it.bookmarkedEventEnvelope.getBookmark().get() > bookmark.get() }
            .filter { it.streamType == streamType }
            .take(limit.toInt())
    }

    private fun readPageEvents(bookmark: Int, limit: Int): List<StreamEnclosedEnvelope<Int>> {
        return events.stream()
            .skip(bookmark.toLong())
            .limit(limit.toLong())
            .toList()
    }

    @TestOnly
    fun getAllEvents(): List<StreamEnclosedEnvelope<Int>> = events.toList()

    @TestOnly
    fun getAllPayloads(): List<Any> = events.map { it.bookmarkedEventEnvelope.getPayload() as Any }

}

data class InMemoryBookmark(
    private val position: Int,
): Bookmark<Int> {
    override fun get(): Int = position
}

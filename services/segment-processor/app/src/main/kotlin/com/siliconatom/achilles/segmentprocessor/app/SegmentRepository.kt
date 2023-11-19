package com.siliconatom.achilles.segmentprocessor.app

import com.siliconatom.achilles.eventstore.api.Bookmark
import com.siliconatom.achilles.eventstore.api.EventStore
import com.siliconatom.achilles.segment.domain.SEGMENT_STREAM
import com.siliconatom.achilles.segment.domain.SegmentConfiguration

class SegmentRepository<T>(
    private val eventStore: EventStore<T>,
    private val emptyBookmark: Bookmark<T>,
) {

    fun loadAll(): List<SegmentConfiguration> {
        val segmentConfigurations = mutableMapOf<String, SegmentConfiguration>()

        var nextBookmark = emptyBookmark
        var currentEventIndex = 0
        do {
            val events = eventStore.fromBookmark(nextBookmark)
            events.forEachIndexed { index, event ->
                currentEventIndex = index
                nextBookmark = event.bookmarkedEventEnvelope.getBookmark()
                if (event.streamType == SEGMENT_STREAM) {
                    val config = segmentConfigurations.computeIfAbsent(event.streamId) { key -> SegmentConfiguration(key) }
                    config.load(listOf(event.bookmarkedEventEnvelope))
                }
            }
        } while (currentEventIndex == 999)

        return segmentConfigurations.values.filter { it.getGroupingKeys().isNotEmpty() }
    }

}
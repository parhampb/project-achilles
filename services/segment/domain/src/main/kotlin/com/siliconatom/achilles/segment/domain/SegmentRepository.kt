package com.siliconatom.achilles.segment.domain

import com.siliconatom.achilles.common.TimeService
import com.siliconatom.achilles.eventstore.api.EventStore
import com.siliconatom.achilles.eventstore.api.StandardMetadata

class SegmentRepository<T> (
    private val eventStore: EventStore<T>,
    private val timeService: TimeService,
) {
    internal fun load(id: String): SegmentConfiguration {
        val events = eventStore.readStream(SEGMENT_STREAM, id)

        if (!events.iterator().hasNext()) {
            throw IllegalArgumentException()
        }

        val aggregate = SegmentConfiguration(id, timeService)
        aggregate.load(events)
        return aggregate
    }

    internal fun save(aggregate: SegmentConfiguration, additionalMetadata: Map<String, Any> = mapOf()) {
        val events = aggregate.getUnpublishedEvents()
        events.forEach { event ->
            event.getMetadata()[StandardMetadata.timestamp] = timeService.now().toString()
            additionalMetadata.entries.forEach {
                event.getMetadata()[it.key] = it.value
            }
        }
        eventStore.append(SEGMENT_STREAM, aggregate.id, events)
        aggregate.commit()
    }
}

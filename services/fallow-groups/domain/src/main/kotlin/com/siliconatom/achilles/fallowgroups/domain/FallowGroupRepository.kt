package com.siliconatom.achilles.fallowgroups.domain

import com.siliconatom.achilles.common.TimeService
import com.siliconatom.achilles.eventstore.api.EventStore
import com.siliconatom.achilles.eventstore.api.StandardMetadata

class FallowGroupRepository<T>(
    private val eventStore: EventStore<T>,
    private val timeService: TimeService,
) {

    internal fun load(id: String): FallowGroupAggregate {
        val aggregate = FallowGroupAggregate(id)
        val events = eventStore.readStream(FALLOW_GROUP_STREAM, id)
        aggregate.load(events)
        return aggregate
    }

    internal fun save(aggregate: FallowGroupAggregate, additionalMetadata: Map<String, Any> = mapOf()) {
        val events = aggregate.getUnpublishedEvents()
        events.forEach { event ->
            event.getMetadata()[StandardMetadata.timestamp] = timeService.now().toString()
            additionalMetadata.entries.forEach {
                event.getMetadata()[it.key] = it.value
            }
        }
        eventStore.append(FALLOW_GROUP_STREAM, aggregate.id, events)
        aggregate.commit()
    }

}
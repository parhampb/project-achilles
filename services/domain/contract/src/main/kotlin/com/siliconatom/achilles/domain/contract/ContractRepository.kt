package com.siliconatom.achilles.domain.contract

import com.siliconatom.achilles.common.TimeService
import com.siliconatom.achilles.eventstore.api.EventStore
import com.siliconatom.achilles.eventstore.api.StandardMetadata

class ContractRepository<T> (
    private val eventStore: EventStore<T>,
    private val timeService: TimeService,
) {
    internal fun load(id: String): ContractConfiguration {
        val aggregate = ContractConfiguration(id)
        val events = eventStore.readStream(CONTRACT_STREAM, id)
        aggregate.load(events)
        return aggregate
    }

    internal fun save(aggregate: ContractConfiguration, additionalMetadata: Map<String, Any> = mapOf()) {
        val events = aggregate.getUnpublishedEvents()
        events.forEach { event ->
            event.getMetadata()[StandardMetadata.timestamp] = timeService.now().toString()
            additionalMetadata.entries.forEach {
                event.getMetadata()[it.key] = it.value
            }
        }
        eventStore.append(CONTRACT_STREAM, aggregate.id, events)
        aggregate.commit()
    }
}
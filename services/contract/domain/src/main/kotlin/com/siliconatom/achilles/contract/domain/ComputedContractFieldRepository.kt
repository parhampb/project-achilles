package com.siliconatom.achilles.contract.domain

import com.siliconatom.achilles.common.TimeService
import com.siliconatom.achilles.eventstore.api.EventStore
import com.siliconatom.achilles.eventstore.api.StandardMetadata

class ComputedContractFieldRepository<T> (
    private val eventStore: EventStore<T>,
    private val timeService: TimeService,
) {
    internal fun load(id: String): ComputedContractFieldConfiguration {
        val aggregate = ComputedContractFieldConfiguration(id)
        val events = eventStore.readStream(COMPUTED_CONTRACT_FIELD_STREAM, id)
        aggregate.load(events)
        return aggregate
    }

    internal fun save(aggregate: ComputedContractFieldConfiguration, additionalMetadata: Map<String, Any> = mapOf()) {
        val events = aggregate.getUnpublishedEvents()
        events.forEach { event ->
            event.getMetadata()[StandardMetadata.timestamp] = timeService.now().toString()
            additionalMetadata.entries.forEach {
                event.getMetadata()[it.key] = it.value
            }
        }
        eventStore.append(COMPUTED_CONTRACT_FIELD_STREAM, aggregate.id, events)
        aggregate.commit()
    }
}
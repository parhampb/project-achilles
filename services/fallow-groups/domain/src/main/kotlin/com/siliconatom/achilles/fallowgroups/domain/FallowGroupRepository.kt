package com.siliconatom.achilles.fallowgroups.domain

import com.siliconatom.achilles.common.TimeService
import com.siliconatom.achilles.eventstore.api.AggregateRoot
import com.siliconatom.achilles.eventstore.api.EventStore
import com.siliconatom.achilles.eventstore.api.StandardMetadata

class FallowGroupRepository<T>(
    private val eventStore: EventStore<T>,
    private val timeService: TimeService,
    private val randomInclusionDecider: RandomInclusionDecider,
) {

    internal fun load(id: String): FallowGroupAggregate {
        val aggregate = FallowGroupAggregate(id)
        val events = eventStore.readStream(FALLOW_GROUP_STREAM, id)
        aggregate.load(events)
        return aggregate
    }

    internal fun loadFallowGroupAccount(fallowGroupId: String, segmentId: String, groupingKeysEncoded: String): FallowGroupAccountAggregate {
        val configAggregate = load(fallowGroupId)
        val accountAggregateId = "$fallowGroupId|$segmentId|$groupingKeysEncoded"
        val aggregate = FallowGroupAccountAggregate(accountAggregateId, configAggregate, randomInclusionDecider)

        val events = eventStore.readStream(FALLOW_GROUP_STREAM, accountAggregateId)
        aggregate.load(events)
        return aggregate
    }

    internal fun save(aggregate: FallowGroupAggregate, additionalMetadata: Map<String, Any> = mapOf()) {
        saveAggregate(aggregate, additionalMetadata)
    }

    internal fun saveFallowGroupAccount(aggregate: FallowGroupAccountAggregate, additionalMetadata: Map<String, Any> = mapOf()) {
        saveAggregate(aggregate, additionalMetadata)
    }

    private fun saveAggregate(aggregate: AggregateRoot, additionalMetadata: Map<String, Any> = mapOf()) {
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
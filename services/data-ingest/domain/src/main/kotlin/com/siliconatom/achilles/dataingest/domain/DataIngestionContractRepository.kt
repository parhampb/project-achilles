package com.siliconatom.achilles.dataingest.domain

import com.siliconatom.achilles.contract.domain.CONTRACT_STREAM
import com.siliconatom.achilles.contract.domain.ContractConfiguration
import com.siliconatom.achilles.eventstore.api.EventStore

class DataIngestionContractRepository<T>(
    private val eventStore: EventStore<T>,
) {

    fun loadContract(id: String): ContractConfiguration {
        val events = eventStore.readStream(CONTRACT_STREAM, id)

        if (!events.iterator().hasNext()) {
            throw IllegalArgumentException()
        }

        val aggregate = ContractConfiguration(id)
        aggregate.load(events)
        return aggregate
    }

}
package com.siliconatom.achilles.domain.dataingest

import com.siliconatom.achilles.domain.contract.CONTRACT_STREAM
import com.siliconatom.achilles.domain.contract.ContractConfiguration
import com.siliconatom.achilles.eventstore.api.EventStore

class DataIngestionContractRepository<T>(
    private val eventStore: EventStore<T>,
) {

    fun loadContract(id: String): ContractConfiguration {
        val aggregate = ContractConfiguration(id)
        val events = eventStore.readStream(CONTRACT_STREAM, id)

        if (!events.iterator().hasNext()) {
            throw IllegalArgumentException()
        }

        aggregate.load(events)
        return aggregate
    }

}
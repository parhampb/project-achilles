package com.siliconatom.achilles.domain.dataingest

class InMemoryDataIngestionRepository: DataIngestionRepository {

    private val events = mutableListOf<ContractEvent>()

    override fun ingest(events: List<ContractEvent>) {
        this.events.addAll(events)
    }

    internal fun getEvents(): List<ContractEvent> {
        return events
    }

}
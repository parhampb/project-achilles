package com.siliconatom.achilles.dataingest.domain

import org.jetbrains.annotations.TestOnly

class InMemoryDataIngestionRepository: DataIngestionRepository<Int> {

    private val events = mutableListOf<ContractEvent>()

    override fun ingest(events: List<ContractEvent>) {
        this.events.addAll(events)
    }

    override fun streamFrom(bookmark: DataIngestionBookmark<Int>): Iterable<EnclosedContractEvent<Int>> {
        return DataIngestIterable(this::readPageEvents, bookmark.get(), 1000)
    }

    override fun batchRead(bookmark: DataIngestionBookmark<Int>, limit: UInt): List<EnclosedContractEvent<Int>> {
        return this.events.mapIndexed { index, event -> EnclosedContractEvent(event.contractId, event.event, InMemoryDataIngestBookmark(index + 1), emptyMap()) }
            .filter { bookmark.get() > it.bookmark.get() }
            .take(limit.toInt())
    }

    @TestOnly
    internal fun getEvents(): List<ContractEvent> {
        return events
    }

    private fun readPageEvents(bookmark: Int, limit: Int): List<EnclosedContractEvent<Int>> {
        return events.stream()
            .skip(bookmark.toLong())
            .limit(limit.toLong())
            .toList()
            .mapIndexed { index, data ->
                EnclosedContractEvent(data.contractId, data.event, InMemoryDataIngestBookmark(index + 1 + bookmark), emptyMap())
            }
    }

}
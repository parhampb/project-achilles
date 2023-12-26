package com.siliconatom.achilles.dataingest.domain

interface DataIngestionRepository<T> {
    fun ingest(events: List<ContractEvent>)
    fun streamFrom(bookmark: DataIngestionBookmark<T>): Iterable<EnclosedContractEvent<T>>

    fun batchRead(bookmark: DataIngestionBookmark<T>, limit: UInt): List<EnclosedContractEvent<T>>

}

interface DataIngestionBookmark<T> {
    fun get(): T
}

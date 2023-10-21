package com.siliconatom.achilles.dataingest.domain

interface DataIngestionRepository {
    fun ingest(events: List<ContractEvent>)
}

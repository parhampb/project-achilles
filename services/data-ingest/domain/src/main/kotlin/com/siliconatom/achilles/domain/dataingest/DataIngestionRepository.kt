package com.siliconatom.achilles.domain.dataingest

interface DataIngestionRepository {
    fun ingest(events: List<ContractEvent>)
}

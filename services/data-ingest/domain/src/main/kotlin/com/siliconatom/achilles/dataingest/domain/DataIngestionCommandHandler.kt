package com.siliconatom.achilles.dataingest.domain

class DataIngestionCommandHandler<EventStoreBookmark, DataIngestBookmark>(
    private val contractRepository: DataIngestionContractRepository<EventStoreBookmark>,
    private val dataIngestionRepository: DataIngestionRepository<DataIngestBookmark>,
) {

    fun handle(command: IngestDataCommand) {
        val contract = contractRepository.loadContract(command.contractId.toString())

        contract.validateEvent(command.event)

        val event = ContractEvent(
            command.contractId,
            command.event,
        )
        dataIngestionRepository.ingest(listOf(event))
    }
}

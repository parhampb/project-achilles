package com.siliconatom.achilles.domain.dataingest

class DataIngestionCommandHandler<T>(
    private val contractRepository: DataIngestionContractRepository<T>,
    private val dataIngestionRepository: DataIngestionRepository,
) {

    fun handle(command: IngestDataCommand) {
        val contract = contractRepository.loadContract(command.contractId)

        contract.validateEvent(command.event)

        val event = ContractEvent(
            command.contractId,
            command.event,
        )
        dataIngestionRepository.ingest(listOf(event))
    }
}

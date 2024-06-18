package com.siliconatom.achilles.dataingest.domain

import com.siliconatom.achilles.contract.domain.ContractRMRepository

class DataIngestionCommandHandler<T>(
    private val dataIngestionRepository: DataIngestionRepository<T>,
    private val contractValidationService: ContractValidationService,
) {

    fun handle(command: IngestDataCommand) {
        contractValidationService.validate(command.contractId, command.event)

        val event = ContractEvent(
            command.contractId,
            command.event,
        )
        dataIngestionRepository.ingest(listOf(event))
    }

    fun handle(command: IngestComputedDataCommand) {
        val event = ContractEvent(
            command.computedContractId,
            mapOf(Pair("value", command.value)),
        )
        dataIngestionRepository.ingest(listOf(event))
    }
}

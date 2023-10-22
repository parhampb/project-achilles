package com.siliconatom.achilles.contract.domain

import com.siliconatom.achilles.common.IdGeneratorService
import java.util.UUID

class ContractCommandHandler<T>(
    private val repository: ContractRepository<T>,
    private val idGenerationService: IdGeneratorService,
) {

    fun handle(command: CreateContractCommand): UUID {
        val id = idGenerationService.generate()

        val contract = ContractConfiguration(id.toString())

        contract.create(command)

        repository.save(contract)

        return id
    }

    fun handle(command: ContractFieldsUpdatedCommand) {
        val contract = repository.load(command.contractId.toString())

        contract.updateFields(command)

        repository.save(contract)
    }

}
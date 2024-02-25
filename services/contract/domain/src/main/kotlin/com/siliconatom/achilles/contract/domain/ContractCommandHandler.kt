package com.siliconatom.achilles.contract.domain

import com.siliconatom.achilles.common.IdGeneratorService
import java.util.UUID

class ContractCommandHandler<T>(
    private val contractRepository: ContractRepository<T>,
    private val computedContractFieldRepository: ComputedContractFieldRepository<T>,
    private val idGenerationService: IdGeneratorService,
) {

    fun handle(command: CreateContractCommand): UUID {
        val id = idGenerationService.generate()

        val contract = ContractConfiguration(id.toString())

        contract.create(command)

        contractRepository.save(contract)

        return id
    }

    fun handle(command: ContractFieldsUpdatedCommand) {
        val contract = contractRepository.load(command.contractId.toString())

        contract.updateFields(command)

        contractRepository.save(contract)
    }

}
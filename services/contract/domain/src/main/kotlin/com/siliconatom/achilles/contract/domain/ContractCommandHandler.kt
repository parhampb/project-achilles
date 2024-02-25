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

    fun handle(command: CreateComputedContractFieldCommand): UUID {
        val id = idGenerationService.generate()

        val contract = ComputedContractFieldConfiguration(id.toString())

        contract.create(command)

        computedContractFieldRepository.save(contract)

        return id
    }

    fun handle(command: AssignComputedContractFieldsCommand) {
        val contract = computedContractFieldRepository.load(command.computedContractFieldId.toString())

        contract.assignFields(command)

        computedContractFieldRepository.save(contract)
    }

}

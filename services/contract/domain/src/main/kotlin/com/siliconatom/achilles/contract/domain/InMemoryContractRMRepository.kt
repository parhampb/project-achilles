package com.siliconatom.achilles.contract.domain

import java.util.*

class InMemoryContractRMRepository: ContractRMRepository {

    private val contracts = mutableMapOf<UUID, Contract>()

    override fun getContract(contractId: UUID): Contract {
        return contracts[contractId] ?: throw IllegalArgumentException()
    }

    override fun listContracts(filter: ListContractQuery): List<Contract> {
        return contracts.values.stream()
            .skip(((filter.page - 1u) * filter.pageSize).toLong())
            .limit(filter.pageSize.toLong())
            .toList()
    }

    fun setRMContract(contract: Contract) {
        contracts[contract.id] = contract
    }
}
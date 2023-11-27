package com.siliconatom.achilles.contract.domain

import java.util.*

class InMemoryContractRMRepository: ContractRMRepository {

    private val contracts = mutableMapOf<UUID, Contract>()

    override fun getContract(contractId: UUID): Contract {
        return contracts[contractId] ?: throw IllegalArgumentException()
    }

    fun setRMContract(contract: Contract) {
        contracts[contract.id] = contract
    }
}
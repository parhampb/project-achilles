package com.siliconatom.achilles.contract.domain

import java.util.UUID

interface ContractRMRepository {
    fun getContract(contractId: UUID): Contract

    fun listContracts(filter: ListContractQuery): List<Contract>
}

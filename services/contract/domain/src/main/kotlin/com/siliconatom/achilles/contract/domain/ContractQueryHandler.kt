package com.siliconatom.achilles.contract.domain

class ContractQueryHandler(
    private val readModel: ContractRMRepository,
) {

    fun handle(query: GetContractQuery): Contract {
        return readModel.getContract(query.contractId)
    }

}
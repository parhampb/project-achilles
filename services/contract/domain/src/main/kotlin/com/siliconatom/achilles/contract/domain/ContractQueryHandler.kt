package com.siliconatom.achilles.contract.domain

class ContractQueryHandler(
    private val contractsReadModel: ContractRMRepository,
    private val contractsComputedFieldsReadModel: ContractComputedFieldsRMRepository,
) {

    fun handle(query: GetContractQuery): Contract {
        return contractsReadModel.getContract(query.contractId)
    }

    fun handle(query: ListContractQuery): List<Contract> {
        return contractsReadModel.listContracts(query)
    }

    fun handle(query: GetContractComputedFieldsQuery): ContractComputedFields {
        return contractsComputedFieldsReadModel.getContractComputedFields(query.computedContractFieldId)
    }

    fun handle(query: ListContractComputedFieldsQuery): List<ContractComputedFields> {
        return contractsComputedFieldsReadModel.listContractComputedFields(query)
    }

}

package com.siliconatom.achilles.contract.domain

import java.util.UUID

interface MappedComputedContractFieldRMRepository {
    fun getFields(contractFields: Set<UUID>): Set<MappedComputedContractField>
}

interface ComputedContractFieldsRMRepository {
    fun getComputedContractField(computedContractFieldId: UUID): ContractComputedFields

    fun listComputedContractFields(filter: ListComputedContractFieldsQuery): List<ContractComputedFields>
}

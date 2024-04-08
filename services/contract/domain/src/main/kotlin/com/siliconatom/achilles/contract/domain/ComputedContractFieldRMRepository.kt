package com.siliconatom.achilles.contract.domain

import java.util.UUID

interface MappedComputedContractFieldRMRepository {
    fun getFields(contractFields: Set<UUID>): Set<MappedComputedContractField>
}

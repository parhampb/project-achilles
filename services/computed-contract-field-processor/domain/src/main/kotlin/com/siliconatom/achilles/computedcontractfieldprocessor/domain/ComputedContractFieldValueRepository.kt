package com.siliconatom.achilles.computedcontractfieldprocessor.domain

import java.util.*

interface ComputedContractFieldValueRepository {

    fun load(computedContractFieldIds: Set<UUID>): Set<MappedComputedContractFieldValue>

    fun save(updatedFieldValues: Set<MappedComputedContractFieldValue>)

}

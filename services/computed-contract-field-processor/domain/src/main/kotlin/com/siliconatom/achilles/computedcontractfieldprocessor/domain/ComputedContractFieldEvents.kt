package com.siliconatom.achilles.computedcontractfieldprocessor.domain

import com.siliconatom.achilles.contract.domain.ContractField
import java.util.*

data class MappedComputedContractFieldValue(
    val computedContractFieldId: UUID,
    val contractId: UUID,
    val field: ContractField,
    val priority: UShort,
    val value: Any,
)

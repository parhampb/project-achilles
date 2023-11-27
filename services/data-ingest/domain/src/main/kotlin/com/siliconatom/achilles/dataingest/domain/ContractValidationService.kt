package com.siliconatom.achilles.dataingest.domain

import com.siliconatom.achilles.contract.domain.ContractRMRepository
import java.util.*

class ContractValidationService(
    private val contractRepository: ContractRMRepository,
) {

    fun validate(contractId: UUID, event: Map<String, Any?>) {
        val contract = contractRepository.getContract(contractId)

        if (!contract.fields.map { it.name }.toSet().containsAll(event.keys)) {
            throw IllegalArgumentException()
        }

        contract.fields.forEach {
            it.validate(event[it.name])
        }
    }
}

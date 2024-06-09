package com.siliconatom.achilles.contract.domain

import java.util.*
import kotlin.collections.LinkedHashSet

class InMemoryMappedComputedContractFieldRMRepository: MappedComputedContractFieldRMRepository {

    private val mappedContractFields = mutableMapOf<UUID, LinkedHashSet<MappedComputedContractField>>()

    override fun getFields(contractFields: Set<UUID>): Set<MappedComputedContractField> {
        val result = LinkedHashSet<MappedComputedContractField>()

        contractFields.forEach { contractField ->
            mappedContractFields[contractField]?.let {
                result.addAll(it)
            }
        }

        return result
    }

    fun mapContractField(mappedField: MappedComputedContractField) {
        val fields = mappedContractFields.getOrPut(mappedField.contractId) { linkedSetOf() }
        fields.add(mappedField)
    }

    fun clearMappings() {
        mappedContractFields.clear()
    }
}

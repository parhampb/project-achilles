package com.siliconatom.achilles.computedcontractfieldprocessor.domain

import java.util.*

class InMemoryComputedContractFieldValueRepository: ComputedContractFieldValueRepository {

    private val computedContractFieldValues = mutableMapOf<UUID, MappedComputedContractFieldValue>()

    override fun load(computedContractFieldIds: Set<UUID>): Set<MappedComputedContractFieldValue> {
        val result = linkedSetOf<MappedComputedContractFieldValue>()
        computedContractFieldIds.forEach { fieldId ->
            computedContractFieldValues[fieldId]?.let { mappedValue ->
                result.add(mappedValue)
            }
        }

        return result
    }

    override fun save(updatedFieldValues: Set<MappedComputedContractFieldValue>) {
        updatedFieldValues.forEach { mappedValue ->
            computedContractFieldValues[mappedValue.computedContractFieldId] = mappedValue
        }
    }

    fun getAllFieldValues(): Set<MappedComputedContractFieldValue> {
        return computedContractFieldValues.values.toSet()
    }

    fun getContractFieldValue(computedContractId: UUID): MappedComputedContractFieldValue? {
        return computedContractFieldValues[computedContractId]
    }

    fun setContractFieldValue(mappedValue: MappedComputedContractFieldValue) {
        computedContractFieldValues[mappedValue.computedContractFieldId] = mappedValue
    }
}

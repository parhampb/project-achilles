package com.siliconatom.achilles.computedcontractfieldprocessor.domain

import com.siliconatom.achilles.contract.domain.MappedComputedContractFieldRMRepository
import java.util.*

class CommandHandler(
    private val computedContractsFieldReadModel: MappedComputedContractFieldRMRepository,
    private val computedContractFieldValuesRepository: ComputedContractFieldValueRepository,
) {

    fun handle(command: ProcessEventCommand) {
        val computedFields = computedContractsFieldReadModel.getFields(setOf(command.contractId))

        if (computedFields.isEmpty()) return

        val computedContractFieldIds = computedFields.map { it.computedContractFieldId }.toSet()

        val computedFieldValues = computedContractFieldValuesRepository.load(computedContractFieldIds)

        val computedFieldValuesAssociated = computedFieldValues.associateBy { it.computedContractFieldId }

        val pendingComputedFieldValuesToBeSaved = mutableMapOf<UUID, MappedComputedContractFieldValue>()

        computedFields.forEach { computedField ->
            command.event[computedField.field.name]?.let { fieldValue ->
                if (
                    pendingComputedFieldValuesToBeSaved.containsKey(computedField.computedContractFieldId) ||
                    computedFieldValuesAssociated.containsKey(computedField.computedContractFieldId)
                ) {
                    val currentValue = pendingComputedFieldValuesToBeSaved[computedField.computedContractFieldId] ?: computedFieldValuesAssociated[computedField.computedContractFieldId]!!
                    if (computedField.priority >= currentValue.priority && fieldValue != currentValue.value) {
                        val updatedFieldValue = MappedComputedContractFieldValue(
                            computedField.computedContractFieldId,
                            computedField.contractId,
                            computedField.field,
                            computedField.priority,
                            fieldValue,
                        )
                        pendingComputedFieldValuesToBeSaved[computedField.computedContractFieldId] = updatedFieldValue
                    }
                } else {
                    val updatedFieldValue = MappedComputedContractFieldValue(
                        computedField.computedContractFieldId,
                        computedField.contractId,
                        computedField.field,
                        computedField.priority,
                        fieldValue,
                    )
                    pendingComputedFieldValuesToBeSaved[computedField.computedContractFieldId] = updatedFieldValue
                }
            }
        }

        computedContractFieldValuesRepository.save(pendingComputedFieldValuesToBeSaved.values.toSet())
    }

}

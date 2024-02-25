package com.siliconatom.achilles.contract.domain

import com.siliconatom.achilles.eventstore.api.AggregateRoot
import java.util.*

class ComputedContractFieldConfiguration(id: String): AggregateRoot(id) {

    private var name = ""
    private var description = ""

    init {
        registerHandler<ComputedContractFieldCreatedEvent>(ComputedContractFieldEvents.CREATE_COMPUTED_CONTRACT_FIELD_EVENT.name) {
            name = it.name
            description = it.description
        }
        registerHandler<ComputedContractFieldAssignedEvent>(ComputedContractFieldEvents.COMPUTED_CONTRACT_FIELD_ASSIGNED_EVENT.name) {

        }
    }

    internal fun create(command: CreateComputedContractFieldCommand) {
        if (versionNumber != 0u) throw IllegalArgumentException()

        add(
            ComputedContractFieldEvents.CREATE_COMPUTED_CONTRACT_FIELD_EVENT.name, ComputedContractFieldCreatedEvent(
                command.name,
                command.description,
            )
        )
    }

    internal fun assignFields(command: AssignComputedContractFieldsCommand) {
        assertContractExists()

        // TODO: check to make sure all the fields are the same type

        command.fields.forEach {
            add(
                ComputedContractFieldEvents.COMPUTED_CONTRACT_FIELD_ASSIGNED_EVENT.name,
                ComputedContractFieldAssignedEvent(
                    it.contractId,
                    it.field,
                    it.priority,
                )
            )
        }
    }

    private fun assertContractExists() {
        if (versionNumber == 0u) throw IllegalArgumentException()
    }

}

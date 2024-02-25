package com.siliconatom.achilles.contract.domain

import com.siliconatom.achilles.eventstore.api.AggregateRoot

class ComputedContractFieldConfiguration(id: String): AggregateRoot(id) {

    private var name = ""
    private var description = ""

    init {
        registerHandler<ComputedContractFieldCreatedEvent>(ComputedContractFieldEvents.CREATE_COMPUTED_CONTRACT_FIELD_EVENT.name) {
            name = it.name
            description = it.description
        }
    }

    fun create(command: CreateComputedContractFieldCommand) {
        if (versionNumber != 0u) throw IllegalArgumentException()

        add(
            ComputedContractFieldEvents.CREATE_COMPUTED_CONTRACT_FIELD_EVENT.name, ComputedContractFieldCreatedEvent(
                command.name,
                command.description,
            )
        )
    }

}
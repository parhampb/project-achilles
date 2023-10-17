package com.siliconatom.achilles.domain.contract

import com.siliconatom.achilles.eventstore.api.AggregateRoot

class ContractConfiguration(id: String): AggregateRoot(id) {

    private var name = ""
    private var description = ""
    private val fields = mutableSetOf<ContractField>()

    init {
        registerHandler<ContractCreatedEvent>(ContractEvents.CREATE_CONTRACT_EVENT.name) {
            name = it.name
            description = it.description
        }
        registerHandler<ContractFieldsAddedEvent>(ContractEvents.CONTRACT_FIELDS_ADDED_EVENT.name) {
            fields.addAll(it.fields)
        }
        registerHandler<ContractFieldsRemovedEvent>(ContractEvents.CONTRACT_FIELDS_REMOVED_EVENT.name) {
            fields.removeAll(it.fields)
        }
        registerHandler<ContractFieldsRenamedEvent>(ContractEvents.CONTRACT_FIELDS_RENAMED_EVENT.name) {
            val oldFields = it.fields.map { renamedField -> renamedField.from }.toSet()
            fields.removeAll(oldFields)

            val newFields = it.fields.map { renamedField -> renamedField.to }.toSet()
            fields.addAll(newFields)
        }
    }

    fun create(command: CreateContractCommand) {
        if (versionNumber != 0u) throw IllegalArgumentException()

        add(
            ContractEvents.CREATE_CONTRACT_EVENT.name, ContractCreatedEvent(
                command.name,
                command.description,
            )
        )
    }

    fun updateFields(command: ContractFieldsUpdatedCommand) {
        assertContractExists()

        val existingFieldNames = fields.map { it.name }.toSet()

        if (command.removedFields.isNotEmpty()) {
            if (!existingFieldNames.containsAll(command.removedFields))
                throw IllegalArgumentException()

            add(
                ContractEvents.CONTRACT_FIELDS_REMOVED_EVENT.name, ContractFieldsRemovedEvent(
                    fields.filter { command.removedFields.contains(it.name) }.toSet()
                )
            )
        }

        if (command.addedFields.isNotEmpty()) {
            val newFieldNames = command.addedFields.map { it.name }.toSet()
            if (newFieldNames.size != command.addedFields.size)
                throw IllegalArgumentException()
            if (existingFieldNames.any { newFieldNames.contains(it) })
                throw IllegalArgumentException()

            add(ContractEvents.CONTRACT_FIELDS_ADDED_EVENT.name, ContractFieldsAddedEvent(command.addedFields))
        }

        if (command.renamedFields.isNotEmpty()) {
            if (!existingFieldNames.containsAll(command.renamedFields.keys))
                throw IllegalArgumentException()
            if (existingFieldNames.any { command.renamedFields.values.contains(it) })
                throw IllegalArgumentException()

            val renamedFields = mutableSetOf<RenamedField>()
            command.renamedFields.forEach { (fromName, toName) ->
                val oldField = fields.find { it.name == fromName }!!
                val newField = ContractField(toName, oldField.type)
                renamedFields.add(RenamedField(oldField, newField))
            }
            add(ContractEvents.CONTRACT_FIELDS_RENAMED_EVENT.name, ContractFieldsRenamedEvent(renamedFields))
        }
    }

    fun validateEvent(event: Map<String, Any>) {
        val existingFieldNames = fields.map { it.name }.toSet()
        val eventFieldNames = event.keys
        if (!eventFieldNames.containsAll(existingFieldNames)) {
            throw IllegalArgumentException()
        }

        fields.forEach { field ->
            val valueAtKey = event[field.name]
            when (field.type) {
                ContractFieldType.STRING -> {
                    if (valueAtKey !is String) {
                        throw IllegalArgumentException()
                    }
                }
                ContractFieldType.INTEGER -> {
                    if (valueAtKey !is Long) {
                        throw IllegalArgumentException()
                    }
                }
                ContractFieldType.DECIMAL -> {
                    if (valueAtKey !is Double) {
                        throw IllegalArgumentException()
                    }
                }
            }
        }
    }

    private fun assertContractExists() {
        if (versionNumber == 0u) throw IllegalArgumentException()
    }

}
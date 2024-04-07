package com.siliconatom.achilles.contractrmp.mappedcomputedfield

import com.siliconatom.achilles.contract.domain.COMPUTED_CONTRACT_FIELD_STREAM
import com.siliconatom.achilles.contract.domain.ComputedContractFieldAssignedEvent
import com.siliconatom.achilles.contract.domain.ComputedContractFieldEvents
import com.siliconatom.achilles.eventstore.api.StreamEnclosedEnvelope
import java.util.UUID
import javax.sql.DataSource

class Worker<T>(
    private val dataSource: DataSource,
    tableName: String = "contracts.mapped_contract_computed_field_rm",
) {

    private val MAP_COMPUTED_CONTRACT_FIELD_SQL = """
        INSERT INTO $tableName (contract_id, contract_field_name, contract_field_type, computed_contract_field_id, priority)
        VALUES (?, ?, ?, ?, ?)
    """.trimIndent()

    fun process(event: StreamEnclosedEnvelope<T>) {
        if (event.streamType != COMPUTED_CONTRACT_FIELD_STREAM) return

        val computedContractFieldId = UUID.fromString(event.streamId)

        when (ComputedContractFieldEvents.valueOf(event.bookmarkedEventEnvelope.getType())) {
            ComputedContractFieldEvents.CREATE_COMPUTED_CONTRACT_FIELD_EVENT -> {}
            ComputedContractFieldEvents.COMPUTED_CONTRACT_FIELD_ASSIGNED_EVENT -> mapContractFieldToComputedContractField(computedContractFieldId, event.bookmarkedEventEnvelope.getPayload())
        }
    }

    private fun mapContractFieldToComputedContractField(computedContractId: UUID, event: ComputedContractFieldAssignedEvent) {
        dataSource.connection.use { conn ->
            conn.prepareStatement(MAP_COMPUTED_CONTRACT_FIELD_SQL).use { stmt ->
                val contractId = UUID.fromString(event.contractId)

                stmt.setObject(1, contractId)
                stmt.setString(2, event.field.name)
                stmt.setString(3, event.field.type.name)
                stmt.setObject(4, computedContractId)
                stmt.setInt(5, event.priority.toInt())

                stmt.executeUpdate()
            }
        }
    }

}
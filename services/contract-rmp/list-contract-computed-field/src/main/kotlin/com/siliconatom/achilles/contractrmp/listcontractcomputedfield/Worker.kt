package com.siliconatom.achilles.contractrmp.listcontractcomputedfield

import com.siliconatom.achilles.contract.domain.*
import com.siliconatom.achilles.eventstore.api.StreamEnclosedEnvelope
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import org.postgresql.util.PGobject
import java.util.UUID
import javax.sql.DataSource

class Worker<T>(
    private val dataSource: DataSource,
    tableName: String = "contracts.contract_computed_fields_list_rm",
) {

    private val json = Json.Default

    private val CREATE_CONTRACT_COMPUTED_FIELDS_SQL = """
        INSERT INTO $tableName (contract_computed_field_id, name, description, mapped_contract_fields)
        VALUES (?, ?, ?, '{}'::jsonb)
        ON CONFLICT DO NOTHING
    """.trimIndent()

    private val ASSIGN_CONTRACT_COMPUTED_FIELDS_SQL = """
        UPDATE $tableName 
        SET mapped_contract_fields = mapped_contract_fields || ?
        WHERE contract_computed_field_id = ?
    """.trimIndent()

    fun process(event: StreamEnclosedEnvelope<T>) {
        if (event.streamType != COMPUTED_CONTRACT_FIELD_STREAM) return

        val computedContractFieldId = UUID.fromString(event.streamId)

        when (ComputedContractFieldEvents.valueOf(event.bookmarkedEventEnvelope.getType())) {
            ComputedContractFieldEvents.CREATE_COMPUTED_CONTRACT_FIELD_EVENT -> createComputedContractField(computedContractFieldId, event.bookmarkedEventEnvelope.getPayload())
            ComputedContractFieldEvents.COMPUTED_CONTRACT_FIELD_ASSIGNED_EVENT -> assignComputedContractField(computedContractFieldId, event.bookmarkedEventEnvelope.getPayload())
        }
    }

    private fun createComputedContractField(computedContractId: UUID, event: ComputedContractFieldCreatedEvent) {
        dataSource.connection.use { conn ->
            conn.prepareStatement(CREATE_CONTRACT_COMPUTED_FIELDS_SQL).use { stmt ->
                stmt.setObject(1, computedContractId)
                stmt.setString(2, event.name)
                stmt.setString(3, event.description)

                stmt.executeUpdate()
            }
        }
    }

    private fun assignComputedContractField(computedContractId: UUID, event: ComputedContractFieldAssignedEvent) {
        dataSource.connection.use { conn ->
            conn.prepareStatement(ASSIGN_CONTRACT_COMPUTED_FIELDS_SQL).use { stmt ->
                val assignedFieldJson = PGobject()
                assignedFieldJson.type = "jsonb"
                assignedFieldJson.value = buildJsonObject {
                    put("${event.contractId}_${event.field.name}", json.encodeToJsonElement(
                        ComputedContractField(event.contractId, event.field, event.priority)
                    ))
                }.toString()

                stmt.setObject(1, assignedFieldJson)
                stmt.setObject(2, computedContractId)

                stmt.executeUpdate()
            }
        }
    }

}

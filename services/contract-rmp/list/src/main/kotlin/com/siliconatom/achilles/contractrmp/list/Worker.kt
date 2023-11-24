package com.siliconatom.achilles.contractrmp.list

import com.siliconatom.achilles.contract.domain.*
import com.siliconatom.achilles.eventstore.api.StreamEnclosedEnvelope
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import org.postgresql.util.PGobject
import java.sql.SQLException
import java.util.UUID
import javax.sql.DataSource

class Worker<T>(
    private val dataSource: DataSource,
    tableName: String = "contracts.contracts_list_rm",
) {

    private val json = Json.Default

    private val CREATE_CONTRACT_SQL = """
        INSERT INTO $tableName (contract_id, name, description, fields)
        VALUES (?, ?, ?, '{}')
    """.trimIndent()

    private val ADD_CONTRACT_FIELDS_SQL = """
        UPDATE $tableName
        SET fields = fields || ?
        WHERE contract_id = ?
    """.trimIndent()

    private val REMOVE_CONTRACT_FIELDS_SQL = """
        UPDATE $tableName
        SET fields = fields - ?
        WHERE contract_id = ?
    """.trimIndent()

    private val RENAME_CONTRACT_FIELDS_SQL = """
        UPDATE $tableName
        SET fields = fields - ? || ?
        WHERE contract_id = ? AND fields ?? ?
    """.trimIndent()

    fun process(event: StreamEnclosedEnvelope<T>) {
        if (event.streamType != CONTRACT_STREAM) return

        val contractId = UUID.fromString(event.streamId)
        when (ContractEvents.valueOf(event.bookmarkedEventEnvelope.getType())) {
            ContractEvents.CREATE_CONTRACT_EVENT -> createContract(contractId, event.bookmarkedEventEnvelope.getPayload())
            ContractEvents.CONTRACT_FIELDS_ADDED_EVENT -> fieldsAdded(contractId, event.bookmarkedEventEnvelope.getPayload())
            ContractEvents.CONTRACT_FIELDS_REMOVED_EVENT -> fieldsRemoved(contractId, event.bookmarkedEventEnvelope.getPayload())
            ContractEvents.CONTRACT_FIELDS_RENAMED_EVENT -> fieldsRenamed(contractId, event.bookmarkedEventEnvelope.getPayload())
        }
    }

    private fun createContract(contractId: UUID, payload: ContractCreatedEvent) {
        dataSource.connection.use { conn ->
            conn.prepareStatement(CREATE_CONTRACT_SQL).use { stmt ->
                stmt.setObject(1, contractId)
                stmt.setString(2, payload.name)
                stmt.setString(3, payload.description)

                stmt.executeUpdate()
            }
        }
    }

    private fun fieldsAdded(contractId: UUID, payload: ContractFieldsAddedEvent) {
        dataSource.connection.use { conn ->
            conn.prepareStatement(ADD_CONTRACT_FIELDS_SQL).use { stmt ->
                val addedFields = PGobject()
                addedFields.type = "jsonb"
                addedFields.value = json.encodeToString(MapSerializer(String.serializer(), ContractField.serializer()), payload.fields.associateBy { it.name })

                stmt.setObject(1, addedFields)
                stmt.setObject(2, contractId)

                stmt.executeUpdate()
            }
        }
    }

    private fun fieldsRemoved(contractId: UUID, payload: ContractFieldsRemovedEvent) {
        dataSource.connection.use { conn ->
            conn.prepareStatement(REMOVE_CONTRACT_FIELDS_SQL).use { stmt ->
                val addedFields = PGobject()
                addedFields.type = "text[]"
                addedFields.value = payload.fields.joinToString(separator = ",", prefix = "{", postfix = "}") { it.name }

                stmt.setObject(1, addedFields)
                stmt.setObject(2, contractId)

                stmt.executeUpdate()
            }
        }
    }

    private fun fieldsRenamed(contractId: UUID, payload: ContractFieldsRenamedEvent) {
        dataSource.connection.use { conn ->
            conn.autoCommit = false
            conn.prepareStatement(RENAME_CONTRACT_FIELDS_SQL).use { stmt ->
                payload.fields.forEach { field ->
                    val newField = PGobject()
                    newField.type = "jsonb"
                    newField.value = json.encodeToString(MapSerializer(String.serializer(), ContractField.serializer()), setOf(field.to).associateBy { it.name })

                    stmt.setString(1, field.from.name)
                    stmt.setObject(2, newField)
                    stmt.setObject(3, contractId)
                    stmt.setObject(4, field.from.name)

                    stmt.addBatch()
                }
                try {
                    stmt.executeBatch()
                    conn.commit()
                } catch (e: SQLException) {
                    conn.rollback()
                    throw e
                }
            }
        }
    }

}

package com.siliconatom.achilles.contractrmp.listcontractcomputedfield

import com.siliconatom.achilles.contract.domain.*
import com.siliconatom.achilles.eventstore.api.InMemoryBookmark
import com.siliconatom.achilles.eventstore.api.PersistedEventEnvelope
import com.siliconatom.achilles.eventstore.api.StreamEnclosedEnvelope
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.sql.ResultSet
import java.util.UUID

class WorkerTest {

    private lateinit var worker: Worker<Int>

    private val computedContractFieldId = UUID.randomUUID().toString()
    private val contractId = UUID.randomUUID().toString()
    private val contractField = ContractField("field1", ContractFieldType.STRING)

    private val contractId2 = UUID.randomUUID().toString()
    private val contractField2 = ContractField("field2", ContractFieldType.STRING)

    private val computedContractFieldName = "computed_contract_field_name"
    private val computedContractFieldDescription = "computed_contract_field_description"

    private val json = Json.Default

    @BeforeEach
    fun setup() {
        val dataSource = TestDataSource.prepare()
        worker = Worker(dataSource)
    }

    @Test
    fun `given no events, when event with stream type other than computed contract field, then do nothing`() {
        val event = StreamEnclosedEnvelope(
            "stream_type_test",
            computedContractFieldId,
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                "event_1",
                version = 1u,
                "payload",
            )
        )

        worker.process(event)

        getAllComputedContractFieldsFromTable().use { rs ->
            assertFalse(rs.next())
        }
    }

    @Test
    fun `given no events, when process CREATE_event, then insert contract computed field entry`() {
        val event = StreamEnclosedEnvelope(
            COMPUTED_CONTRACT_FIELD_STREAM,
            computedContractFieldId,
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                ComputedContractFieldEvents.CREATE_COMPUTED_CONTRACT_FIELD_EVENT.name,
                version = 1u,
                ComputedContractFieldCreatedEvent(
                    computedContractFieldName,
                    computedContractFieldDescription,
                ),
            ),
        )

        worker.process(event)

        getAllComputedContractFieldsFromTable().use { rs ->
            rs.next()

            assertEquals(computedContractFieldId, rs.getString("contract_computed_field_id"))
            assertEquals(computedContractFieldName, rs.getString("name"))
            assertEquals(computedContractFieldDescription, rs.getString("description"))
            assertEquals("{}", rs.getString("mapped_contract_fields"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given contract computed field exists, when reprocess CREATE_event, then do nothing`() {
        createComputedContractField(computedContractFieldId, computedContractFieldName, computedContractFieldDescription)

        val event = StreamEnclosedEnvelope(
            COMPUTED_CONTRACT_FIELD_STREAM,
            computedContractFieldId,
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                ComputedContractFieldEvents.CREATE_COMPUTED_CONTRACT_FIELD_EVENT.name,
                version = 1u,
                ComputedContractFieldCreatedEvent(
                    computedContractFieldName,
                    computedContractFieldDescription,
                ),
            ),
        )

        worker.process(event)

        getAllComputedContractFieldsFromTable().use { rs ->
            rs.next()

            assertEquals(computedContractFieldId, rs.getString("contract_computed_field_id"))
            assertEquals(computedContractFieldName, rs.getString("name"))
            assertEquals(computedContractFieldDescription, rs.getString("description"))
            assertEquals("{}", rs.getString("mapped_contract_fields"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given computed field exists, when process ASSIGNED_Event, then add field to entry`() {
        createComputedContractField(computedContractFieldId, computedContractFieldName, computedContractFieldDescription)

        val event = StreamEnclosedEnvelope(
            COMPUTED_CONTRACT_FIELD_STREAM,
            computedContractFieldId,
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                ComputedContractFieldEvents.COMPUTED_CONTRACT_FIELD_ASSIGNED_EVENT.name,
                version = 1u,
                ComputedContractFieldAssignedEvent(
                    contractId,
                    contractField,
                    priority = 10u,
                ),
            ),
        )

        worker.process(event)

        getAllComputedContractFieldsFromTable().use { rs ->
            rs.next()

            assertEquals(computedContractFieldId, rs.getString("contract_computed_field_id"))
            assertEquals(computedContractFieldName, rs.getString("name"))
            assertEquals(computedContractFieldDescription, rs.getString("description"))
            assertEquals(buildJsonObject {
                put("${contractId}_${contractField.name}", json.encodeToJsonElement(ComputedContractField(contractId, contractField, priority = 10u)))
            }, json.parseToJsonElement(rs.getString("mapped_contract_fields")))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given computed field exists, when reprocessing ASSIGNED_Event, then do nothing`() {
        createComputedContractField(
            computedContractFieldId,
            computedContractFieldName,
            computedContractFieldDescription,
            contractId,
            contractField,
        )

        val event = StreamEnclosedEnvelope(
            COMPUTED_CONTRACT_FIELD_STREAM,
            computedContractFieldId,
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                ComputedContractFieldEvents.COMPUTED_CONTRACT_FIELD_ASSIGNED_EVENT.name,
                version = 1u,
                ComputedContractFieldAssignedEvent(
                    contractId,
                    contractField,
                    priority = 10u,
                ),
            ),
        )

        worker.process(event)

        getAllComputedContractFieldsFromTable().use { rs ->
            rs.next()

            assertEquals(computedContractFieldId, rs.getString("contract_computed_field_id"))
            assertEquals(computedContractFieldName, rs.getString("name"))
            assertEquals(computedContractFieldDescription, rs.getString("description"))
            assertEquals(buildJsonObject {
                put("${contractId}_${contractField.name}", json.encodeToJsonElement(ComputedContractField(contractId, contractField, priority = 10u)))
            }, json.parseToJsonElement(rs.getString("mapped_contract_fields")))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given computed field with assigned contract field, when processing ASSIGNED_Event with different contract field, then add contract field to entry`() {
        createComputedContractField(
            computedContractFieldId,
            computedContractFieldName,
            computedContractFieldDescription,
            contractId,
            contractField,
        )

        val event = StreamEnclosedEnvelope(
            COMPUTED_CONTRACT_FIELD_STREAM,
            computedContractFieldId,
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                ComputedContractFieldEvents.COMPUTED_CONTRACT_FIELD_ASSIGNED_EVENT.name,
                version = 1u,
                ComputedContractFieldAssignedEvent(
                    contractId2,
                    contractField2,
                    priority = 20u,
                ),
            ),
        )

        worker.process(event)

        getAllComputedContractFieldsFromTable().use { rs ->
            rs.next()

            assertEquals(computedContractFieldId, rs.getString("contract_computed_field_id"))
            assertEquals(computedContractFieldName, rs.getString("name"))
            assertEquals(computedContractFieldDescription, rs.getString("description"))
            assertEquals(buildJsonObject {
                put("${contractId}_${contractField.name}", json.encodeToJsonElement(ComputedContractField(contractId, contractField, priority = 10u)))
                put("${contractId2}_${contractField2.name}", json.encodeToJsonElement(ComputedContractField(contractId2, contractField2, priority = 20u)))
            }, json.parseToJsonElement(rs.getString("mapped_contract_fields")))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given computed field with assigned contract field, when processing ASSIGNED_Event with field in the same contract, then add contract field to list`() {
        createComputedContractField(
            computedContractFieldId,
            computedContractFieldName,
            computedContractFieldDescription,
            contractId,
            contractField,
        )

        val event = StreamEnclosedEnvelope(
            COMPUTED_CONTRACT_FIELD_STREAM,
            computedContractFieldId,
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                ComputedContractFieldEvents.COMPUTED_CONTRACT_FIELD_ASSIGNED_EVENT.name,
                version = 1u,
                ComputedContractFieldAssignedEvent(
                    contractId,
                    contractField2,
                    priority = 20u,
                ),
            ),
        )

        worker.process(event)

        getAllComputedContractFieldsFromTable().use { rs ->
            rs.next()

            assertEquals(computedContractFieldId, rs.getString("contract_computed_field_id"))
            assertEquals(computedContractFieldName, rs.getString("name"))
            assertEquals(computedContractFieldDescription, rs.getString("description"))
            assertEquals(buildJsonObject {
                put("${contractId}_${contractField.name}", json.encodeToJsonElement(ComputedContractField(contractId, contractField, priority = 10u)))
                put("${contractId}_${contractField2.name}", json.encodeToJsonElement(ComputedContractField(contractId, contractField2, priority = 20u)))
            }, json.parseToJsonElement(rs.getString("mapped_contract_fields")))

            assertFalse(rs.next())
        }
    }

    private fun createComputedContractField(
        computedContractFieldId: String,
        computedContractFieldName: String,
        computedContractFieldDescription: String,
        mappedContractId: String? = null,
        mappedContractField: ContractField? = null,
        mappedContractFieldPriority: UShort? = 10u,
    ) {
        TestDataSource.executeUpdate("""
            INSERT INTO ${TestDataSource.CONTRACTS_SCHEMA}.contract_computed_fields_list_rm (contract_computed_field_id, name, description, mapped_contract_fields)
            VALUES ('$computedContractFieldId', '$computedContractFieldName', '$computedContractFieldDescription', ${
                if (mappedContractId != null) """'{"${mappedContractId}_${mappedContractField!!.name}":${json.encodeToString(ComputedContractField(mappedContractId, mappedContractField, mappedContractFieldPriority!!))}}'""" else "'{}'::jsonb"
            })
        """.trimIndent())
    }

    private fun getAllComputedContractFieldsFromTable(): ResultSet {
        return TestDataSource.executeQuery("""
            SELECT position, contract_computed_field_id, name, description, mapped_contract_fields
            FROM ${TestDataSource.CONTRACTS_SCHEMA}.contract_computed_fields_list_rm
            ORDER BY position ASC
        """.trimIndent())
    }

}

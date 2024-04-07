package com.siliconatom.achilles.contractrmp.mappedcomputedfield

import com.siliconatom.achilles.contract.domain.*
import com.siliconatom.achilles.eventstore.api.InMemoryBookmark
import com.siliconatom.achilles.eventstore.api.PersistedEventEnvelope
import com.siliconatom.achilles.eventstore.api.StreamEnclosedEnvelope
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

    @BeforeEach
    fun setup() {
        val dataSource = TestDataSource.prepare()
        worker = Worker(dataSource)
    }

    @Test
    fun `given no events, when process ASSIGNED_Event, then insert contract field mapping`() {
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

            assertEquals(contractId, rs.getString("contract_id"))
            assertEquals(contractField.name, rs.getString("contract_field_name"))
            assertEquals(contractField.type.name, rs.getString("contract_field_type"))
            assertEquals(computedContractFieldId, rs.getString("computed_contract_field_id"))
            assertEquals(10, rs.getInt("priority"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given mapped contract field, when process ASSIGNED_Event with same contract and different field name, then insert contract field mapping`() {
        addComputedContractField(contractId, contractField, computedContractFieldId, priority = 10u)

        val anotherField = ContractField("field2", ContractFieldType.STRING)

        val event = StreamEnclosedEnvelope(
            COMPUTED_CONTRACT_FIELD_STREAM,
            computedContractFieldId,
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                ComputedContractFieldEvents.COMPUTED_CONTRACT_FIELD_ASSIGNED_EVENT.name,
                version = 1u,
                ComputedContractFieldAssignedEvent(
                    contractId,
                    anotherField,
                    priority = 20u,
                ),
            ),
        )

        worker.process(event)

        getAllComputedContractFieldsFromTable().use { rs ->
            rs.next()

            assertEquals(contractId, rs.getString("contract_id"))
            assertEquals(anotherField.name, rs.getString("contract_field_name"))
            assertEquals(anotherField.type.name, rs.getString("contract_field_type"))
            assertEquals(computedContractFieldId, rs.getString("computed_contract_field_id"))
            assertEquals(20, rs.getInt("priority"))

            rs.next()

            assertEquals(contractId, rs.getString("contract_id"))
            assertEquals(contractField.name, rs.getString("contract_field_name"))
            assertEquals(contractField.type.name, rs.getString("contract_field_type"))
            assertEquals(computedContractFieldId, rs.getString("computed_contract_field_id"))
            assertEquals(10, rs.getInt("priority"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given mapped contract field, when process ASSIGNED_Event with different contract and same field name, then insert contract field mapping`() {
        addComputedContractField(contractId, contractField, computedContractFieldId, priority = 10u)

        val anotherContractId = UUID.randomUUID().toString()

        val event = StreamEnclosedEnvelope(
            COMPUTED_CONTRACT_FIELD_STREAM,
            computedContractFieldId,
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                ComputedContractFieldEvents.COMPUTED_CONTRACT_FIELD_ASSIGNED_EVENT.name,
                version = 1u,
                ComputedContractFieldAssignedEvent(
                    anotherContractId,
                    contractField,
                    priority = 20u,
                ),
            ),
        )

        worker.process(event)

        getAllComputedContractFieldsFromTable().use { rs ->
            rs.next()

            assertEquals(anotherContractId, rs.getString("contract_id"))
            assertEquals(contractField.name, rs.getString("contract_field_name"))
            assertEquals(contractField.type.name, rs.getString("contract_field_type"))
            assertEquals(computedContractFieldId, rs.getString("computed_contract_field_id"))
            assertEquals(20, rs.getInt("priority"))

            rs.next()

            assertEquals(contractId, rs.getString("contract_id"))
            assertEquals(contractField.name, rs.getString("contract_field_name"))
            assertEquals(contractField.type.name, rs.getString("contract_field_type"))
            assertEquals(computedContractFieldId, rs.getString("computed_contract_field_id"))
            assertEquals(10, rs.getInt("priority"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given mapped contract field, when process ASSIGNED_Event with same contract and same field name, then throw IllegalArgumentException`() {
        addComputedContractField(contractId, contractField, computedContractFieldId, priority = 10u)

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
                    priority = 20u,
                ),
            ),
        )

        val e = assertThrows<Exception> { worker.process(event) }

        getAllComputedContractFieldsFromTable().use { rs ->
            rs.next()

            assertEquals(contractId, rs.getString("contract_id"))
            assertEquals(contractField.name, rs.getString("contract_field_name"))
            assertEquals(contractField.type.name, rs.getString("contract_field_type"))
            assertEquals(computedContractFieldId, rs.getString("computed_contract_field_id"))
            assertEquals(10, rs.getInt("priority"))

            assertFalse(rs.next())
        }
    }

    private fun addComputedContractField(
        contractId: String,
        contractField: ContractField,
        computedContractFieldId: String,
        priority: UShort,
    ) {
        TestDataSource.executeUpdate("""
            INSERT INTO ${TestDataSource.CONTRACTS_SCHEMA}.mapped_contract_computed_field_rm (contract_id, contract_field_name, contract_field_type, computed_contract_field_id, priority)
            VALUES ('$contractId', '${contractField.name}', '${contractField.type.name}', '$computedContractFieldId', $priority)
        """.trimIndent())
    }

    private fun getAllComputedContractFieldsFromTable(): ResultSet {
        return TestDataSource.executeQuery("""
            SELECT position, contract_id, contract_field_name, contract_field_type, computed_contract_field_id, priority
            FROM ${TestDataSource.CONTRACTS_SCHEMA}.mapped_contract_computed_field_rm
            ORDER BY priority DESC
        """.trimIndent())
    }

}

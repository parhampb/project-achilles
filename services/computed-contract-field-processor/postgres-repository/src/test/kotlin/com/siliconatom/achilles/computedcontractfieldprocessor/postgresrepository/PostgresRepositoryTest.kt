package com.siliconatom.achilles.computedcontractfieldprocessor.postgresrepository

import com.siliconatom.achilles.common.FakeTimeService
import com.siliconatom.achilles.computedcontractfieldprocessor.domain.MappedComputedContractFieldValue
import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.contract.domain.ContractFieldType
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import java.time.Instant
import java.util.*

class PostgresRepositoryTest {

    private lateinit var repository: PostgresRepository

    private val now = Instant.now()
    private val timeService = FakeTimeService(now)

    private val computedContractFieldId1 = UUID.randomUUID()
    private val computedContractFieldId2 = UUID.randomUUID()

    private val contractId = UUID.randomUUID()
    private val contractField = ContractField(
        name = "fieldA",
        type = ContractFieldType.STRING,
    )

    private val priority1: UShort = 1u
    private val priority2: UShort = 2u

    @BeforeEach
    fun setup() {
        val dataSource = TestDataSource.prepare()

        repository = PostgresRepository(dataSource, timeService)
    }

    @Test
    fun `given no events exist, when loading events for ids, then return an empty set`() {
        val events = repository.load(setOf(computedContractFieldId1, computedContractFieldId2))

        assertTrue(events.isEmpty())
    }

    @Test
    fun `given 1 event exists for id1, when id1 and id2 supplied, then return only value for id1`() {
        val event = MappedComputedContractFieldValue(
            computedContractFieldId1,
            contractId,
            contractField,
            priority1,
            value = "valueA"
        )
        addData(event)

        val events = repository.load(setOf(computedContractFieldId1, computedContractFieldId2))

        assertEquals(setOf(event), events)
    }

    @Test
    fun `given 2 event exists for id1 and id2, when id1 and id2 supplied, then return both values`() {
        val event1 = MappedComputedContractFieldValue(
            computedContractFieldId1,
            contractId,
            contractField,
            priority1,
            value = "valueA"
        )
        addData(event1)

        val event2 = MappedComputedContractFieldValue(
            computedContractFieldId2,
            contractId,
            contractField,
            priority1,
            value = "valueA"
        )
        addData(event2)

        val events = repository.load(setOf(computedContractFieldId1, computedContractFieldId2))

        assertEquals(setOf(event1, event2), events)
    }

    @Test
    fun `given 1 event exists for id3, when id1 supplied, then return an empty set`() {
        val anotherComputedContractFieldId1 = UUID.randomUUID()
        val event = MappedComputedContractFieldValue(
            anotherComputedContractFieldId1,
            contractId,
            contractField,
            priority1,
            value = "valueA"
        )
        addData(event)

        val events = repository.load(setOf(computedContractFieldId1))

        assertTrue(events.isEmpty())
    }

    @Test
    fun `given 2 events exists for id1, when id1 supplied, then return latest event only`() {
        val event1 = MappedComputedContractFieldValue(
            computedContractFieldId1,
            contractId,
            contractField,
            priority1,
            value = "valueA"
        )
        addData(event1)

        val event2 = MappedComputedContractFieldValue(
            computedContractFieldId1,
            contractId,
            contractField,
            priority2,
            value = "valueB"
        )
        addData(event2)

        val events = repository.load(setOf(computedContractFieldId1))

        assertEquals(setOf(event2), events)
    }

    @ParameterizedTest
    @EnumSource(ContractFieldType::class)
    fun `given event value saved as type, when event is loaded, then value is of correct type`(type: ContractFieldType) {
        val event = MappedComputedContractFieldValue(
            computedContractFieldId1,
            contractId,
            field = ContractField(
                name = "fieldA",
                type = type,
            ),
            priority1,
            value = when (type) {
                ContractFieldType.STRING -> "valueA"
                ContractFieldType.BOOLEAN -> true
                ContractFieldType.INTEGER -> 5L
                ContractFieldType.DECIMAL -> 3.14
            }
        )
        addData(event)

        val events = repository.load(setOf(computedContractFieldId1))

        assertEquals(setOf(event), events)
    }

    @Test
    fun `given empty event set, when saving to repository, then do nothing`() {
        repository.save(emptySet())

        TestDataSource.executeQuery("""
            SELECT computed_contract_field_id, contract_id, contract_field_name, contract_field_type, priority, field_value
            FROM ${TestDataSource.CONTRACTS_SCHEMA}.computed_contract_field_values
            ORDER BY cdc_tx_id DESC, cdc_index DESC
        """.trimIndent()).use { rs ->
            assertFalse(rs.next())
        }
    }

    @Test
    fun `given 1 event, when saving to repository, then save item`() {
        val event = MappedComputedContractFieldValue(
            computedContractFieldId1,
            contractId,
            contractField,
            priority1,
            value = "valueA"
        )

        repository.save(setOf(event))

        TestDataSource.executeQuery("""
            SELECT computed_contract_field_id, contract_id, contract_field_name, contract_field_type, priority, field_value
            FROM ${TestDataSource.CONTRACTS_SCHEMA}.computed_contract_field_values
            ORDER BY cdc_tx_id DESC, cdc_index DESC
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(computedContractFieldId1, UUID.fromString(rs.getString("computed_contract_field_id")))
            assertEquals(contractId, UUID.fromString(rs.getString("contract_id")))
            assertEquals(contractField, ContractField(
                name = rs.getString("contract_field_name"),
                type = ContractFieldType.valueOf(rs.getString("contract_field_type")),
            ))
            assertEquals(priority1, rs.getShort("priority").toUShort())
            assertEquals("valueA" , rs.getString("field_value"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given multiple events, when saving to repository, then save all items`() {
        val event1 = MappedComputedContractFieldValue(
            computedContractFieldId1,
            contractId,
            contractField,
            priority1,
            value = "valueA"
        )

        val event2 = MappedComputedContractFieldValue(
            computedContractFieldId2,
            contractId,
            contractField,
            priority2,
            value = "valueB"
        )

        repository.save(setOf(event1, event2))

        TestDataSource.executeQuery("""
            SELECT computed_contract_field_id, contract_id, contract_field_name, contract_field_type, priority, field_value
            FROM ${TestDataSource.CONTRACTS_SCHEMA}.computed_contract_field_values
            ORDER BY cdc_tx_id DESC, cdc_index DESC
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(computedContractFieldId2, UUID.fromString(rs.getString("computed_contract_field_id")))
            assertEquals(contractId, UUID.fromString(rs.getString("contract_id")))
            assertEquals(contractField, ContractField(
                name = rs.getString("contract_field_name"),
                type = ContractFieldType.valueOf(rs.getString("contract_field_type")),
            ))
            assertEquals(priority2 , rs.getShort("priority").toUShort())
            assertEquals("valueB" , rs.getString("field_value"))

            rs.next()

            assertEquals(computedContractFieldId1, UUID.fromString(rs.getString("computed_contract_field_id")))
            assertEquals(contractId, UUID.fromString(rs.getString("contract_id")))
            assertEquals(contractField, ContractField(
                name = rs.getString("contract_field_name"),
                type = ContractFieldType.valueOf(rs.getString("contract_field_type")),
            ))
            assertEquals(priority1 , rs.getShort("priority").toUShort())
            assertEquals("valueA" , rs.getString("field_value"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given existing data, when new event is provided, then save new event`() {
        val event1 = MappedComputedContractFieldValue(
            computedContractFieldId1,
            contractId,
            contractField,
            priority1,
            value = "valueA"
        )
        addData(event1)

        val event2 = MappedComputedContractFieldValue(
            computedContractFieldId1,
            contractId,
            contractField,
            priority2,
            value = "valueB"
        )

        repository.save(setOf(event2))

        TestDataSource.executeQuery("""
            SELECT computed_contract_field_id, contract_id, contract_field_name, contract_field_type, priority, field_value
            FROM ${TestDataSource.CONTRACTS_SCHEMA}.computed_contract_field_values
            ORDER BY cdc_tx_id DESC, cdc_index DESC
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(computedContractFieldId1, UUID.fromString(rs.getString("computed_contract_field_id")))
            assertEquals(contractId, UUID.fromString(rs.getString("contract_id")))
            assertEquals(contractField, ContractField(
                name = rs.getString("contract_field_name"),
                type = ContractFieldType.valueOf(rs.getString("contract_field_type")),
            ))
            assertEquals(priority2 , rs.getShort("priority").toUShort())
            assertEquals("valueB" , rs.getString("field_value"))

            rs.next()

            assertEquals(computedContractFieldId1, UUID.fromString(rs.getString("computed_contract_field_id")))
            assertEquals(contractId, UUID.fromString(rs.getString("contract_id")))
            assertEquals(contractField, ContractField(
                name = rs.getString("contract_field_name"),
                type = ContractFieldType.valueOf(rs.getString("contract_field_type")),
            ))
            assertEquals(priority1 , rs.getShort("priority").toUShort())
            assertEquals("valueA" , rs.getString("field_value"))

            assertFalse(rs.next())
        }
    }

    private fun addData(fieldValue: MappedComputedContractFieldValue) {
        TestDataSource.executeUpdate("""
            INSERT INTO ${TestDataSource.CONTRACTS_SCHEMA}.computed_contract_field_values (cdc_tx_id, cdc_index, changed_at, computed_contract_field_id, contract_id, contract_field_name, contract_field_type, priority, field_value)
            VALUES (txid_current(), 1, now(), '${fieldValue.computedContractFieldId}', '${fieldValue.contractId}', '${fieldValue.field.name}', '${fieldValue.field.type.name}', ${fieldValue.priority}, '${fieldValue.value}')
        """.trimIndent())
    }

}

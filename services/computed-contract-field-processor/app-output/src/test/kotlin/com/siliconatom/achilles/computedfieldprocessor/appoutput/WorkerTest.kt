package com.siliconatom.achilles.computedfieldprocessor.appoutput

import com.siliconatom.achilles.computedcontractfieldprocessor.domain.MappedComputedContractFieldValue
import com.siliconatom.achilles.computedcontractfieldprocessor.postgresrepository.PostgresComputedContractFieldValueBookmark
import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.contract.domain.ContractFieldType
import io.ktor.client.engine.mock.*
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.*
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkerTest {

    private val baseUrl = "http://localhost"
    private val apiKey = "super-secret-key"

    private val tableName = "${TestDataSource.CONTRACTS_SCHEMA}.computed_contract_field_values"

    private val computedContractFieldId = UUID.randomUUID()
    private val contractId = UUID.randomUUID()

    private val fieldString = ContractField("field_string", ContractFieldType.STRING)
    private val fieldInteger = ContractField("field_integer", ContractFieldType.INTEGER)
    private val fieldDecimal = ContractField("field_decimal", ContractFieldType.DECIMAL)
    private val fieldBoolean = ContractField("field_boolean", ContractFieldType.BOOLEAN)

    private val emptyBookmark = PostgresComputedContractFieldValueBookmark(cdcTxId = 0, cdcIndex = 0)

    private val now = Instant.now().truncatedTo(ChronoUnit.MICROS)

    private fun setup(engine: MockEngine): Worker {
        val dataSource = TestDataSource.prepare()
        return Worker(
            dataSource,
            baseUrl,
            apiKey,
            engine,
        )
    }

    @Test
    fun `given no rows available, when process is called, then return null bookmark and no requests to fallow groups service`() {
        val engine = MockEngine { respondOk() }
        val worker = setup(engine)

        val newBookmark = worker.process(emptyBookmark)

        assertNull(newBookmark)
        assertTrue(engine.requestHistory.isEmpty())
    }

    @Test
    fun `given 2 rows available, when reading without an initial bookmark, then return bookmark at tail of table and send 2 http requests`() = runBlocking {
        val fiveSeconds = now.plusSeconds(5)

        val engine = MockEngine { respondOk() }
        val worker = setup(engine)

        TestDataSource.executeUpdate("""
            INSERT INTO ${TestDataSource.CONTRACTS_SCHEMA}.computed_contract_field_values (cdc_tx_id, cdc_index, changed_at, computed_contract_field_id, contract_id, contract_field_name, contract_field_type, priority, field_value)
            VALUES (1, 1, '$now', '$computedContractFieldId', '$contractId', '${fieldString.name}', '${fieldString.type.name}', 1, 'value_a'),
                (2, 1, '$fiveSeconds', '$computedContractFieldId', '$contractId', '${fieldString.name}', '${fieldString.type.name}', 1, 'value_b')
        """.trimIndent())

        val newBookmark = worker.process(emptyBookmark)

        assertEquals(PostgresComputedContractFieldValueBookmark(cdcTxId = 2L, cdcIndex = 1), newBookmark)

        val expected = listOf(
            Pair("$baseUrl/ingest-computed", """{"computedContractId":"$computedContractFieldId","value":"value_a"}"""),
            Pair("$baseUrl/ingest-computed", """{"computedContractId":"$computedContractFieldId","value":"value_b"}"""),
        )

        val actual = engine.requestHistory.map { Pair(it.url.toString(), it.body.toByteArray().decodeToString()) }

        assertEquals(expected, actual)
    }

    @Test
    fun `given 2 rows, when reading with bookmark after the first row, then return bookmark at tail of table and only send single http request`() = runBlocking {
        val fiveSeconds = now.plusSeconds(5)

        val engine = MockEngine { respondOk() }
        val worker = setup(engine)

        TestDataSource.executeUpdate("""
            INSERT INTO ${TestDataSource.CONTRACTS_SCHEMA}.computed_contract_field_values (cdc_tx_id, cdc_index, changed_at, computed_contract_field_id, contract_id, contract_field_name, contract_field_type, priority, field_value)
            VALUES (1, 1, '$now', '$computedContractFieldId', '$contractId', '${fieldString.name}', '${fieldString.type.name}', 1, 'value_a'),
                (2, 1, '$fiveSeconds', '$computedContractFieldId', '$contractId', '${fieldString.name}', '${fieldString.type.name}', 1, 'value_b')
        """.trimIndent())

        val bookmark = PostgresComputedContractFieldValueBookmark(cdcTxId = 1L, cdcIndex = 1)
        val newBookmark = worker.process(bookmark)

        assertEquals(PostgresComputedContractFieldValueBookmark(cdcTxId = 2L, cdcIndex = 1), newBookmark)

        val expected = listOf(
            Pair("$baseUrl/ingest-computed", """{"computedContractId":"$computedContractFieldId","value":"value_b"}"""),
        )

        val actual = engine.requestHistory.map { Pair(it.url.toString(), it.body.toByteArray().decodeToString()) }

        assertEquals(expected, actual)
    }

    @Test
    fun `given field value of string, when field updated, then send json value with type string`() = runBlocking {
        val engine = MockEngine { respondOk() }
        val worker = setup(engine)

        TestDataSource.executeUpdate("""
            INSERT INTO ${TestDataSource.CONTRACTS_SCHEMA}.computed_contract_field_values (cdc_tx_id, cdc_index, changed_at, computed_contract_field_id, contract_id, contract_field_name, contract_field_type, priority, field_value)
            VALUES (1, 1, '$now', '$computedContractFieldId', '$contractId', '${fieldString.name}', '${fieldString.type.name}', 1, 'value_a')
        """.trimIndent())

        val newBookmark = worker.process(emptyBookmark)

        assertEquals(PostgresComputedContractFieldValueBookmark(cdcTxId = 1L, cdcIndex = 1), newBookmark)

        val expected = listOf(
            Pair("$baseUrl/ingest-computed", """{"computedContractId":"$computedContractFieldId","value":"value_a"}"""),
        )

        val actual = engine.requestHistory.map { Pair(it.url.toString(), it.body.toByteArray().decodeToString()) }

        assertEquals(expected, actual)
    }

    @Test
    fun `given field value of integer, when field updated, then send json value with type number`() = runBlocking {
        val engine = MockEngine { respondOk() }
        val worker = setup(engine)

        TestDataSource.executeUpdate("""
            INSERT INTO ${TestDataSource.CONTRACTS_SCHEMA}.computed_contract_field_values (cdc_tx_id, cdc_index, changed_at, computed_contract_field_id, contract_id, contract_field_name, contract_field_type, priority, field_value)
            VALUES (1, 1, '$now', '$computedContractFieldId', '$contractId', '${fieldInteger.name}', '${fieldInteger.type.name}', 1, '100')
        """.trimIndent())

        val newBookmark = worker.process(emptyBookmark)

        assertEquals(PostgresComputedContractFieldValueBookmark(cdcTxId = 1L, cdcIndex = 1), newBookmark)

        val expected = listOf(
            Pair("$baseUrl/ingest-computed", """{"computedContractId":"$computedContractFieldId","value":100}"""),
        )

        val actual = engine.requestHistory.map { Pair(it.url.toString(), it.body.toByteArray().decodeToString()) }

        assertEquals(expected, actual)
    }

    @Test
    fun `given field value of decimal, when field updated, then send json value with type number`() = runBlocking {
        val engine = MockEngine { respondOk() }
        val worker = setup(engine)

        TestDataSource.executeUpdate("""
            INSERT INTO ${TestDataSource.CONTRACTS_SCHEMA}.computed_contract_field_values (cdc_tx_id, cdc_index, changed_at, computed_contract_field_id, contract_id, contract_field_name, contract_field_type, priority, field_value)
            VALUES (1, 1, '$now', '$computedContractFieldId', '$contractId', '${fieldDecimal.name}', '${fieldDecimal.type.name}', 1, 3.14)
        """.trimIndent())

        val newBookmark = worker.process(emptyBookmark)

        assertEquals(PostgresComputedContractFieldValueBookmark(cdcTxId = 1L, cdcIndex = 1), newBookmark)

        val expected = listOf(
            Pair("$baseUrl/ingest-computed", """{"computedContractId":"$computedContractFieldId","value":3.14}"""),
        )

        val actual = engine.requestHistory.map { Pair(it.url.toString(), it.body.toByteArray().decodeToString()) }

        assertEquals(expected, actual)
    }

    @Test
    fun `given field value of boolean, when field updated, then send json value with type boolean`() = runBlocking {
        val engine = MockEngine { respondOk() }
        val worker = setup(engine)

        TestDataSource.executeUpdate("""
            INSERT INTO ${TestDataSource.CONTRACTS_SCHEMA}.computed_contract_field_values (cdc_tx_id, cdc_index, changed_at, computed_contract_field_id, contract_id, contract_field_name, contract_field_type, priority, field_value)
            VALUES (1, 1, '$now', '$computedContractFieldId', '$contractId', '${fieldBoolean.name}', '${fieldBoolean.type.name}', 1, 'true')
        """.trimIndent())

        val newBookmark = worker.process(emptyBookmark)

        assertEquals(PostgresComputedContractFieldValueBookmark(cdcTxId = 1L, cdcIndex = 1), newBookmark)

        val expected = listOf(
            Pair("$baseUrl/ingest-computed", """{"computedContractId":"$computedContractFieldId","value":true}"""),
        )

        val actual = engine.requestHistory.map { Pair(it.url.toString(), it.body.toByteArray().decodeToString()) }

        assertEquals(expected, actual)
    }

}

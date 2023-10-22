package com.siliconatom.achilles.dataingest.postgresrepository

import com.siliconatom.achilles.common.FakeTimeService
import com.siliconatom.achilles.dataingest.domain.ContractEvent
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant
import java.time.ZoneId
import java.util.*
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PostgresDataIngestRepositoryTest {

    private lateinit var repository: PostgresDataIngestRepository

    private val contractId = UUID.randomUUID()
    private val now = Instant.now()
    private val timeService = FakeTimeService(now)
    private val utc = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of("UTC")))
    private val tableName = "${TestDataSource.DATA_INGEST_SCHEMA}.data_ingest_events"

    private val GET_ALL_ROWS_SQL = """
        SELECT tx_id, event_position, inserted_at, contract_id, payload, metadata, payload_hash
        FROM $tableName
        ORDER BY tx_id, event_position
    """.trimIndent()

    @BeforeEach
    fun setup() {
        val dataSource = TestDataSource.prepare()
        repository = PostgresDataIngestRepository(dataSource, timeService, tableName)
    }

    @Test
    fun `given empty events list, when ingesting to repository, then do nothing`() {
        repository.ingest(emptyList())

        TestDataSource.executeQuery(GET_ALL_ROWS_SQL).use { rs ->
            assertFalse(rs.next())
        }
    }

    @Test
    fun `given an event, when ingesting to repository, then save event`() {
        val events = listOf(
            ContractEvent(contractId, mapOf(Pair("fieldA", "valueA"))),
        )
        val payloadHash = "a3ecaf81fd9bd459ae08c3884845f8d9"

        repository.ingest(events)

        TestDataSource.executeQuery(GET_ALL_ROWS_SQL).use { rs ->
            rs.next()

            assertEquals(1, rs.getShort("event_position"))
            assertEquals(now, rs.getTimestamp("inserted_at", utc).toInstant())
            assertEquals(contractId.toString(), rs.getString("contract_id"))
            assertEquals("""{"fieldA": "valueA"}""", rs.getString("payload"))
            assertEquals("{}", rs.getString("metadata"))
            assertEquals(payloadHash, rs.getString("payload_hash"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given list of event, when ingesting to repository, then save event with correct event position`() {
        val contractId2 = UUID.randomUUID()
        val events = listOf(
            ContractEvent(contractId, mapOf(Pair("fieldA", "valueA"))),
            ContractEvent(contractId2, mapOf(Pair("fieldB", "valueB"))),
        )
        val payloadHashes = listOf(
            "a3ecaf81fd9bd459ae08c3884845f8d9",
            "5d894d6969f5b5b3518c44144b16ecf8",
        )

        val actualTxIdMax = TestDataSource.getCurrentMaxTxId() + 1

        repository.ingest(events)

        TestDataSource.executeQuery(GET_ALL_ROWS_SQL).use { rs ->
            rs.next()

            assertEquals(actualTxIdMax, rs.getLong("tx_id"))
            assertEquals(1, rs.getShort("event_position"))
            assertEquals(now, rs.getTimestamp("inserted_at", utc).toInstant())
            assertEquals(contractId.toString(), rs.getString("contract_id"))
            assertEquals("""{"fieldA": "valueA"}""", rs.getString("payload"))
            assertEquals("{}", rs.getString("metadata"))
            assertEquals(payloadHashes[0], rs.getString("payload_hash"))

            rs.next()

            assertEquals(actualTxIdMax, rs.getLong("tx_id"))
            assertEquals(2, rs.getShort("event_position"))
            assertEquals(now, rs.getTimestamp("inserted_at", utc).toInstant())
            assertEquals(contractId2.toString(), rs.getString("contract_id"))
            assertEquals("""{"fieldB": "valueB"}""", rs.getString("payload"))
            assertEquals("{}", rs.getString("metadata"))
            assertEquals(payloadHashes[1], rs.getString("payload_hash"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given 2 events with same payload and different contract id, when ingesting to repository, then save events`() {
        val contractId2 = UUID.randomUUID()
        val events = listOf(
            ContractEvent(contractId, mapOf(Pair("fieldA", "valueA"))),
            ContractEvent(contractId2, mapOf(Pair("fieldA", "valueA"))),
        )

        repository.ingest(events)

        TestDataSource.executeQuery(GET_ALL_ROWS_SQL).use { rs ->
            rs.next()

            assertEquals(contractId.toString(), rs.getString("contract_id"))
            assertEquals("""{"fieldA": "valueA"}""", rs.getString("payload"))

            rs.next()

            assertEquals(contractId2.toString(), rs.getString("contract_id"))
            assertEquals("""{"fieldA": "valueA"}""", rs.getString("payload"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given 2 events with same contract id and same payloads, when ingesting to repository, then throw IllegalArgumentException`() {
        val events = listOf(
            ContractEvent(contractId, mapOf(Pair("fieldA", "valueA"))),
            ContractEvent(contractId, mapOf(Pair("fieldA", "valueA"))),
        )

        val e = assertThrows<Exception> { repository.ingest(events) }
    }

    @Test
    fun `given event saved, when event is ingested with same contract id and payload, then throw IllegalArgumentException`() {
        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (tx_id, event_position, inserted_at, contract_id, payload, metadata, payload_hash)
            VALUES(txid_current(), 1, now(), '$contractId', '{"fieldA":"valueA"}', '{}', 'a3ecaf81fd9bd459ae08c3884845f8d9')
        """.trimIndent())

        val events = listOf(
            ContractEvent(contractId, mapOf(Pair("fieldA", "valueA"))),
        )

        val e = assertThrows<Exception> { repository.ingest(events) }
    }

}

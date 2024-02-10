package com.siliconatom.achilles.dataingest.postgresrepository

import com.siliconatom.achilles.common.FakeTimeService
import com.siliconatom.achilles.dataingest.domain.ContractEvent
import com.siliconatom.achilles.dataingest.domain.EnclosedContractEvent
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.*
import kotlin.concurrent.thread
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PostgresDataIngestRepositoryTest {

    private lateinit var repository: PostgresDataIngestRepository

    private val contractId = UUID.randomUUID()
    private val now = Instant.now().truncatedTo(ChronoUnit.MICROS)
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
        repository = PostgresDataIngestRepository(dataSource, dataSource, timeService, tableName)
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

            println(now)
            println(rs.getTimestamp("inserted_at").toInstant())
            println(rs.getTimestamp("inserted_at", utc).toInstant())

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

    @Test
    fun `given events, when streamFrom is called with empty bookmark, then events are returned`() {
        val bookmark = PostgresDataIngestBookmark.createEmpty()
        val iterable = repository.streamFrom(bookmark).iterator()

        insertData(listOf(
            InsertDataFields(contractId.toString(), payload = """{"fieldA":"valueA"}""", metadata = "{}"),
        ))

        val actualData = iterable.iterator().next()
        val expectedData = ContractEvent(
            contractId,
            mapOf(Pair("fieldA", "valueA")),
        )
        assertEquals(expectedData, actualData.toContractEvent())
    }

    @Test
    fun `given events, when streamFrom is called with specific bookmark, then next events are returned`() {
        insertData(listOf(
            InsertDataFields(contractId.toString(), payload = """{"fieldA":"valueA"}""", metadata = "{}", txId = 1),
            InsertDataFields(contractId.toString(), payload = """{"fieldB":"valueB"}""", metadata = "{}", txId = 2),
        ))
        val bookmark = PostgresDataIngestBookmark(txId = 1L, eventPosition = 1)
        val iterable = repository.streamFrom(bookmark).iterator()

        val actualData = iterable.iterator().next()
        val expectedData = ContractEvent(
            contractId,
            mapOf(Pair("fieldB", "valueB")),
        )
        assertEquals(expectedData, actualData.toContractEvent())
    }

    @Test
    fun `given no events, when streamFrom is called with empty bookmark and event added in after, then new events are returned`() {
        val bookmark = PostgresDataIngestBookmark.createEmpty()
        val iterable = repository.streamFrom(bookmark).iterator()

        var actualData: EnclosedContractEvent<PostgresDataIngestBookmark>? = null
        val nextReaderThread = thread(start = true) {
            actualData = iterable.iterator().next()
        }

        // make sure the wait has been called in ingest iterator
        Thread.sleep(2000)

        insertData(listOf(
            InsertDataFields(contractId.toString(), payload = """{"fieldA":"valueA"}""", metadata = "{}"),
        ))

        nextReaderThread.join()

        val expectedData = ContractEvent(
            contractId,
            mapOf(Pair("fieldA", "valueA")),
        )
        assertEquals(expectedData, actualData?.toContractEvent())
    }

    @Test
    fun `given no events, when batchRead is called, then return empty list`() {
        val bookmark = PostgresDataIngestBookmark.createEmpty()

        val actualData = repository.batchRead(bookmark, limit = 5u)

        assertTrue(actualData.isEmpty())
    }

    @Test
    fun `given 2 events, when batchRead with limit of 1 is called, then return first item only`() {
        insertData(listOf(
            InsertDataFields(contractId.toString(), payload = """{"fieldA":"valueA"}""", metadata = "{}", txId = 1),
            InsertDataFields(contractId.toString(), payload = """{"fieldB":"valueB"}""", metadata = "{}", txId = 2),
        ))
        val bookmark = PostgresDataIngestBookmark(txId = 0L, eventPosition = 0)

        val actual = repository.batchRead(bookmark, limit = 1u)
            .map { it.toContractEvent() }

        val expected = listOf(
            ContractEvent(
                contractId,
                mapOf(Pair("fieldA", "valueA")),
            ),
        )

        assertEquals(expected, actual)
    }

    @Test
    fun `given 2 events, when batchRead with limit of 1 is called with bookmark of 1, then return second item`() {
        insertData(listOf(
            InsertDataFields(contractId.toString(), payload = """{"fieldA":"valueA"}""", metadata = "{}", txId = 1),
            InsertDataFields(contractId.toString(), payload = """{"fieldB":"valueB"}""", metadata = "{}", txId = 2),
        ))
        val bookmark = PostgresDataIngestBookmark(txId = 1L, eventPosition = 1)

        val actual = repository.batchRead(bookmark, limit = 1u)
            .map { it.toContractEvent() }

        val expected = listOf(
            ContractEvent(
                contractId,
                mapOf(Pair("fieldB", "valueB")),
            ),
        )

        assertEquals(expected, actual)
    }

    @Test
    fun `given 2 events, when batchRead with limit of 5 is called, then return all items`() {
        insertData(listOf(
            InsertDataFields(contractId.toString(), payload = """{"fieldA":"valueA"}""", metadata = "{}", txId = 1),
            InsertDataFields(contractId.toString(), payload = """{"fieldB":"valueB"}""", metadata = "{}", txId = 2),
        ))
        val bookmark = PostgresDataIngestBookmark(txId = 0L, eventPosition = 0)

        val actual = repository.batchRead(bookmark, limit = 5u)
            .map { it.toContractEvent() }

        val expected = listOf(
            ContractEvent(
                contractId,
                mapOf(Pair("fieldA", "valueA")),
            ),
            ContractEvent(
                contractId,
                mapOf(Pair("fieldB", "valueB")),
            ),
        )

        assertEquals(expected, actual)
    }

    private fun EnclosedContractEvent<PostgresDataIngestBookmark>.toContractEvent(): ContractEvent {
        return ContractEvent(contractId, event)
    }

    private data class InsertDataFields(
        val contractId: String,
        val payload: String,
        val metadata: String,
        val txId: Int? = null,
        var payloadHash: String = "",
    )

    private fun insertData(data: List<InsertDataFields>) {
        val md5Hasher = MessageDigest.getInstance("MD5")
        data.forEach {
            it.payloadHash = md5Hasher.digest(it.payload.encodeToByteArray())
                .joinToString(separator = "") { byte -> "%02x".format(byte) }
        }

        val insertSql = """
            INSERT INTO $tableName (tx_id, event_position, inserted_at, contract_id, payload, metadata, payload_hash)
            VALUES ${data.mapIndexed { index, it ->
                "(${it.txId ?: "txid_current()"}, ${index + 1}, now(), '${it.contractId}', '${it.payload}', '${it.metadata}', '${it.payloadHash}')"        
            }.joinToString()}
        """.trimIndent()

        print(insertSql)

        TestDataSource.executeUpdate(insertSql)
    }

}

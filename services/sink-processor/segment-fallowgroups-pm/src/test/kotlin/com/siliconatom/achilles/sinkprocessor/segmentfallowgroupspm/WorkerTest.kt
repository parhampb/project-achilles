package com.siliconatom.achilles.sinkprocessor.segmentfallowgroupspm

import com.siliconatom.achilles.segmentprocessor.postgresrepository.PostgresSegmentProcessorBookmark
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

    private val tableName = "${TestDataSource.SEGMENT_PROCESSOR_SCHEMA}.grouping_key_segments"

    private val segmentId = UUID.randomUUID()
    private val fallowGroupId = UUID.randomUUID()
    private val emptyBookmark = PostgresSegmentProcessorBookmark(enteredAt = Instant.EPOCH, enteredAtTxId = 0L)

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

        val newBookmark = worker.process(fallowGroupId, emptyBookmark)

        assertNull(newBookmark)
        assertTrue(engine.requestHistory.isEmpty())
    }

    @Test
    fun `given 2 rows available, when reading without an initial bookmark, then return bookmark at tail of table and send 2 http requests`() = runBlocking {
        val fiveSeconds = now.plusSeconds(5)

        val engine = MockEngine { respondOk() }
        val worker = setup(engine)

        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, entered_at, entered_at_tx_id, metadata, payload, state)
            VALUES ('$segmentId', '[10]', '$now', 1, '{}'::jsonb, '{}'::jsonb, '{}'::jsonb),
                ('$segmentId', '[20,"test_user",30]', '$fiveSeconds', 2, '{}'::jsonb, '{}'::jsonb, '{}'::jsonb)
        """.trimIndent())

        val newBookmark = worker.process(fallowGroupId, emptyBookmark)

        assertEquals(PostgresSegmentProcessorBookmark(enteredAt = fiveSeconds, enteredAtTxId = 2L), newBookmark)

        val expected = listOf(
            Pair("$baseUrl/$fallowGroupId/add", """{"segmentId":"$segmentId","groupingKeys":[10]}"""),
            Pair("$baseUrl/$fallowGroupId/add", """{"segmentId":"$segmentId","groupingKeys":[20,"test_user",30]}"""),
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
            INSERT INTO $tableName (segment_id, grouping_keys, entered_at, entered_at_tx_id, metadata, payload, state)
            VALUES ('$segmentId', '[10]', '$now', 1, '{}'::jsonb, '{}'::jsonb, '{}'::jsonb),
                ('$segmentId', '[20,"test_user",30]', '$fiveSeconds', 2, '{}'::jsonb, '{}'::jsonb, '{}'::jsonb)
        """.trimIndent())

        val bookmark = PostgresSegmentProcessorBookmark(enteredAt = now, enteredAtTxId = 1L)
        val newBookmark = worker.process(fallowGroupId, bookmark)

        assertEquals(PostgresSegmentProcessorBookmark(enteredAt = fiveSeconds, enteredAtTxId = 2L), newBookmark)

        val expected = listOf(
            Pair("$baseUrl/$fallowGroupId/add", """{"segmentId":"$segmentId","groupingKeys":[20,"test_user",30]}"""),
        )

        val actual = engine.requestHistory.map { Pair(it.url.toString(), it.body.toByteArray().decodeToString()) }

        assertEquals(expected, actual)
    }

    @Test
    fun `given 1 row that has not entered, when reading, then return null bookmark and no requests to fallow groups`() = runBlocking {
        val engine = MockEngine { respondOk() }
        val worker = setup(engine)

        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, entered_at, entered_at_tx_id, metadata, payload, state)
            VALUES ('$segmentId', '[10]', NULL, NULL, '{}'::jsonb, '{}'::jsonb, '{}'::jsonb)
        """.trimIndent())

        val newBookmark = worker.process(fallowGroupId, emptyBookmark)

        assertNull(newBookmark)
        assertTrue(engine.requestHistory.isEmpty())
    }

    @Test
    fun `given 2 row with only 1 entered, when reading, then return bookmark with entered time of the entered row and 1 request to fallow groups`() = runBlocking {
        val engine = MockEngine { respondOk() }
        val worker = setup(engine)

        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, entered_at, entered_at_tx_id, metadata, payload, state)
            VALUES ('$segmentId', '[10]', '$now', 1, '{}'::jsonb, '{}'::jsonb, '{}'::jsonb),
                ('$segmentId', '[20,"test_user",30]', NULL, NULL, '{}'::jsonb, '{}'::jsonb, '{}'::jsonb)
        """.trimIndent())

        val newBookmark = worker.process(fallowGroupId, emptyBookmark)

        assertEquals(PostgresSegmentProcessorBookmark(enteredAt = now, enteredAtTxId = 1L), newBookmark)

        val expected = listOf(
            Pair("$baseUrl/$fallowGroupId/add", """{"segmentId":"$segmentId","groupingKeys":[10]}"""),
        )

        val actual = engine.requestHistory.map { Pair(it.url.toString(), it.body.toByteArray().decodeToString()) }

        assertEquals(expected, actual)
    }

}

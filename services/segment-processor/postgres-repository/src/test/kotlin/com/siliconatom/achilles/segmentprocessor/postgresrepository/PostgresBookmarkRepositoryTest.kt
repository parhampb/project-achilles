package com.siliconatom.achilles.segmentprocessor.postgresrepository

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.*

class PostgresBookmarkRepositoryTest {

    private val utc = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of("UTC")))
    private val now = Instant.now().truncatedTo(ChronoUnit.MICROS)

    private lateinit var repository: PostgresBookmarkRepository

    private val processName = "processName"

    @BeforeEach
    fun setup() {
        val dataSource = TestDataSource.prepare()
        repository = PostgresBookmarkRepository(dataSource)
    }

    @Test
    fun `given no bookmark, when loading bookmark, then return empty bookmark`() {
        val bookmark = repository.load(processName)
        assertEquals(PostgresSegmentProcessorBookmark(enteredAt = Instant.EPOCH, enteredAtTxId = 0L), bookmark)
    }

    @Test
    fun `given no bookmark, when saving bookmark, then save bookmark`() {
        val enteredAt = now
        val enteredAtTxId = 15L
        val bookmark = PostgresSegmentProcessorBookmark(enteredAt, enteredAtTxId)
        repository.save(processName, bookmark)

        TestDataSource.executeQuery("SELECT * FROM ${TestDataSource.SEGMENT_PROCESSOR_SCHEMA}.bookmarks").use { rs ->
            rs.next()

            assertEquals(processName, rs.getString("process_name"))
            assertEquals(enteredAt, rs.getTimestamp("entered_at", utc).toInstant())
            assertEquals(enteredAtTxId, rs.getLong("entered_at_tx_id"))

            // make sure no more rows are saved
            assertFalse(rs.next())
        }
    }

    @Test
    fun `given bookmark, when loading bookmark, then return correct bookmark value`() {
        val enteredAt = now
        val enteredAtTxId = 15L

        TestDataSource.executeUpdate("""
            INSERT INTO ${TestDataSource.SEGMENT_PROCESSOR_SCHEMA}.bookmarks (process_name, entered_at, entered_at_tx_id)
            VALUES ('$processName', '$enteredAt', $enteredAtTxId)
        """.trimIndent())

        val bookmark = repository.load(processName)
        assertEquals(PostgresSegmentProcessorBookmark(enteredAt, enteredAtTxId), bookmark)
    }

    @Test
    fun `given bookmark, when saving bookmark, then update bookmark to new value`() {
        val enteredAt = now
        val enteredAtTxId = 15L

        val initialEnteredAt = enteredAt.minusSeconds(500)

        TestDataSource.executeUpdate("""
            INSERT INTO ${TestDataSource.SEGMENT_PROCESSOR_SCHEMA}.bookmarks (process_name, entered_at, entered_at_tx_id)
            VALUES ('$processName', '$initialEnteredAt', 5)
        """.trimIndent())

        repository.save(processName, PostgresSegmentProcessorBookmark(enteredAt, enteredAtTxId))

        TestDataSource.executeQuery("SELECT * FROM ${TestDataSource.SEGMENT_PROCESSOR_SCHEMA}.bookmarks").use { rs ->
            rs.next()

            assertEquals(processName, rs.getString("process_name"))
            assertEquals(enteredAt, rs.getTimestamp("entered_at", utc).toInstant())
            assertEquals(enteredAtTxId, rs.getLong("entered_at_tx_id"))

            // make sure no more rows are saved
            assertFalse(rs.next())
        }
    }

}

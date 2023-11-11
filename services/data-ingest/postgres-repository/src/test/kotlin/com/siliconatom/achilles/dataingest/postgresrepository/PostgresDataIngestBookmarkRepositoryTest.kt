package com.siliconatom.achilles.dataingest.postgresrepository

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class PostgresDataIngestBookmarkRepositoryTest {

    private lateinit var repository: PostgresDataIngestBookmarkRepository

    private val processName = "processName"

    @BeforeEach
    fun setup() {
        val dataSource = TestDataSource.prepare()
        repository = PostgresDataIngestBookmarkRepository(dataSource)
    }

    @Test
    fun `given no bookmark, when loading bookmark, then return empty bookmark`() {
        val bookmark = repository.load(processName)
        assertEquals(PostgresDataIngestBookmark(txId = 0, eventPosition = 0), bookmark)
    }

    @Test
    fun `given no bookmark, when saving bookmark, then save bookmark`() {
        val txId = 15L
        val eventPosition = 3
        val bookmark = PostgresDataIngestBookmark(txId, eventPosition)
        repository.save(processName, bookmark)

        TestDataSource.executeQuery("SELECT * FROM ${TestDataSource.DATA_INGEST_SCHEMA}.bookmarks").use { rs ->
            rs.next()

            assertEquals(processName, rs.getString("process_name"))
            assertEquals(txId, rs.getLong("tx_id"))
            assertEquals(eventPosition, rs.getInt("event_position"))

            // make sure no more rows are saved
            assertFalse(rs.next())
        }
    }

    @Test
    fun `given bookmark, when loading bookmark, then return correct bookmark value`() {
        val txId = 15L
        val eventPosition = 3

        TestDataSource.executeUpdate("""
            INSERT INTO ${TestDataSource.DATA_INGEST_SCHEMA}.bookmarks (process_name, tx_id, event_position)
            VALUES ('$processName', $txId, $eventPosition)
        """.trimIndent())

        val bookmark = repository.load(processName)
        assertEquals(PostgresDataIngestBookmark(txId, eventPosition), bookmark)
    }

    @Test
    fun `given bookmark, when saving bookmark, then update bookmark to new value`() {
        val updatedTxId = 20L
        val updatedEventPosition = 10

        TestDataSource.executeUpdate("""
            INSERT INTO ${TestDataSource.DATA_INGEST_SCHEMA}.bookmarks (process_name, tx_id, event_position)
            VALUES ('$processName', 15, 3)
        """.trimIndent())

        repository.save(processName, PostgresDataIngestBookmark(updatedTxId, updatedEventPosition))

        TestDataSource.executeQuery("SELECT * FROM ${TestDataSource.DATA_INGEST_SCHEMA}.bookmarks").use { rs ->
            rs.next()

            assertEquals(processName, rs.getString("process_name"))
            assertEquals(updatedTxId, rs.getLong("tx_id"))
            assertEquals(updatedEventPosition, rs.getInt("event_position"))

            // make sure no more rows are saved
            assertFalse(rs.next())
        }
    }

}

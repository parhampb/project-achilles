package com.siliconatom.achilles.eventstore.postgres

import com.siliconatom.achilles.common.database.SqlSource
import com.siliconatom.achilles.common.database.TestDataSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class PostgresBookmarkRepositoryTest {

    private val dataSourceUtil = TestDataSource(listOf(
        SqlSource("event_store", "/database-eventstore-postgres"),
        SqlSource("alternative_schema", "/test-database-eventstore-postgres"),
    ))

    private lateinit var repository: PostgresBookmarkRepository

    private val bookmarkTableName = "event_store.bookmarks"
    private val processName = "processName"

    @BeforeEach
    fun setup() {
        dataSourceUtil.reset()
        repository = PostgresBookmarkRepository(TestDataSource.Companion.dataSource)
    }

    @Test
    fun `given no bookmark, when loading bookmark, then return empty bookmark`() {
        val bookmark = repository.load(processName)
        assertEquals(PostgresBookmark(txId = 0, version = 0), bookmark)
    }

    @Test
    fun `given no bookmark, when saving bookmark, then save bookmark`() {
        val txId = 15L
        val version = 3
        val bookmark = PostgresBookmark(txId, version)
        repository.save(processName, bookmark)

        dataSourceUtil.executeQuery("SELECT * FROM $bookmarkTableName").use { rs ->
            rs.next()

            assertEquals(processName, rs.getString("process_name"))
            assertEquals(txId, rs.getLong("tx_id"))
            assertEquals(version, rs.getInt("version"))

            // make sure no more rows are saved
            assertFalse(rs.next())
        }
    }

    @Test
    fun `given bookmark, when loading bookmark, then return correct bookmark value`() {
        val txId = 15L
        val version = 3

        dataSourceUtil.executeUpdate("""
            INSERT INTO $bookmarkTableName (process_name, tx_id, version)
            VALUES ('${processName}', ${txId}, $version)
        """.trimIndent())

        val bookmark = repository.load(processName)
        assertEquals(PostgresBookmark(txId, version), bookmark)
    }

    @Test
    fun `given bookmark, when saving bookmark, then update bookmark to new value`() {
        val updatedTxId = 20L
        val updatedVersion = 10

        dataSourceUtil.executeUpdate("""
            INSERT INTO $bookmarkTableName (process_name, tx_id, version)
            VALUES ('${processName}', 15, 3)
        """.trimIndent())

        repository.save(processName, PostgresBookmark(updatedTxId, updatedVersion))

        dataSourceUtil.executeQuery("SELECT * FROM $bookmarkTableName").use { rs ->
            rs.next()

            assertEquals(processName, rs.getString("process_name"))
            assertEquals(updatedTxId, rs.getLong("tx_id"))
            assertEquals(updatedVersion, rs.getInt("version"))

            // make sure no more rows are saved
            assertFalse(rs.next())
        }
    }

    @Nested
    inner class DifferentTableName {

        private val altTableName = "alternative_schema.alt_bookmarks"

        @BeforeEach
        fun setup() {
            repository = PostgresBookmarkRepository(TestDataSource.Companion.dataSource, altTableName)
        }

        @Test
        fun `given bookmark, when loading bookmark from alt table, then return correct bookmark value`() {
            val txId = 15L
            val version = 3

            dataSourceUtil.executeUpdate("""
                INSERT INTO $altTableName (process_name, tx_id, version)
                VALUES ('${processName}', ${txId}, $version)
            """.trimIndent())

            val bookmark = repository.load(processName)
            assertEquals(PostgresBookmark(txId, version), bookmark)
        }

        @Test
        fun `given no bookmark, when saving bookmark to alt table, then save new bookmark`() {
            val txId = 15L
            val version = 3
            val bookmark = PostgresBookmark(txId, version)
            repository.save(processName, bookmark)

            dataSourceUtil.executeQuery("SELECT * FROM $altTableName").use { rs ->
                rs.next()

                assertEquals(processName, rs.getString("process_name"))
                assertEquals(txId, rs.getLong("tx_id"))
                assertEquals(version, rs.getInt("version"))

                // make sure no more rows are saved
                assertFalse(rs.next())
            }
        }
    }

}
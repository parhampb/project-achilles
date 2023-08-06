package com.siliconatom.achilles.eventstore.postgres

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class PostgresBookmarkRepositoryTest {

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
        assertEquals(PostgresBookmark(txId = 0, version = 0), bookmark)
    }

    @Test
    fun `given no bookmark, when saving bookmark, then save bookmark`() {
        val txId = 15L
        val version = 3
        val bookmark = PostgresBookmark(txId, version)
        repository.save(processName, bookmark)

        TestDataSource.executeQuery("SELECT * FROM ${TestDataSource.EVENTSTORE_SCHEMA}.bookmarks").use { rs ->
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

        TestDataSource.executeUpdate("""
            INSERT INTO ${TestDataSource.EVENTSTORE_SCHEMA}.bookmarks (process_name, tx_id, version)
            VALUES ('${processName}', ${txId}, $version)
        """.trimIndent())

        val bookmark = repository.load(processName)
        assertEquals(PostgresBookmark(txId, version), bookmark)
    }

    @Test
    fun `given bookmark, when saving bookmark, then update bookmark to new value`() {
        val updatedTxId = 20L
        val updatedVersion = 10

        TestDataSource.executeUpdate("""
            INSERT INTO ${TestDataSource.EVENTSTORE_SCHEMA}.bookmarks (process_name, tx_id, version)
            VALUES ('${processName}', 15, 3)
        """.trimIndent())

        repository.save(processName, PostgresBookmark(updatedTxId, updatedVersion))

        TestDataSource.executeQuery("SELECT * FROM ${TestDataSource.EVENTSTORE_SCHEMA}.bookmarks").use { rs ->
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

        private val altTableName = "${TestDataSource.ALT_EVENTSTORE_SCHEMA}.alt_bookmarks"

        @BeforeEach
        fun setup() {
            val dataSource = TestDataSource.prepare()
            repository = PostgresBookmarkRepository(dataSource, altTableName)
        }

        @Test
        fun `given bookmark, when loading bookmark from alt table, then return correct bookmark value`() {
            val txId = 15L
            val version = 3

            TestDataSource.executeUpdate("""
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

            TestDataSource.executeQuery("SELECT * FROM $altTableName").use { rs ->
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
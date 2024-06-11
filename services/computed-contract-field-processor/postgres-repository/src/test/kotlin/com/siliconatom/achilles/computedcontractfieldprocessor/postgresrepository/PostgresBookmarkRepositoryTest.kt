package com.siliconatom.achilles.computedcontractfieldprocessor.postgresrepository

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.*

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
        assertEquals(PostgresComputedContractFieldProcessorBookmark(cdcTxId = 0L, cdcIndex = 0), bookmark)
    }

    @Test
    fun `given no bookmark, when saving bookmark, then save bookmark`() {
        val cdcTxId = 15L
        val cdcIndex = 1
        val bookmark = PostgresComputedContractFieldProcessorBookmark(cdcTxId, cdcIndex)
        repository.save(processName, bookmark)

        TestDataSource.executeQuery("SELECT * FROM ${TestDataSource.CONTRACTS_SCHEMA}.computed_contract_field_values_bookmarks").use { rs ->
            rs.next()

            assertEquals(processName, rs.getString("process_name"))
            assertEquals(cdcTxId, rs.getLong("cdc_tx_id"))
            assertEquals(cdcIndex, rs.getInt("cdc_index"))

            // make sure no more rows are saved
            assertFalse(rs.next())
        }
    }

    @Test
    fun `given bookmark, when loading bookmark, then return correct bookmark value`() {
        val cdcTxId = 15L
        val cdcIndex = 1

        TestDataSource.executeUpdate("""
            INSERT INTO ${TestDataSource.CONTRACTS_SCHEMA}.computed_contract_field_values_bookmarks (process_name, cdc_tx_id, cdc_index)
            VALUES ('$processName', $cdcTxId, $cdcIndex)
        """.trimIndent())

        val bookmark = repository.load(processName)
        assertEquals(PostgresComputedContractFieldProcessorBookmark(cdcTxId, cdcIndex), bookmark)
    }

    @Test
    fun `given bookmark, when saving bookmark, then update bookmark to new value`() {
        val cdcTxId = 15L
        val cdcIndex = 3

        TestDataSource.executeUpdate("""
            INSERT INTO ${TestDataSource.CONTRACTS_SCHEMA}.computed_contract_field_values_bookmarks (process_name, cdc_tx_id, cdc_index)
            VALUES ('$processName', 10, 1)
        """.trimIndent())

        repository.save(processName, PostgresComputedContractFieldProcessorBookmark(cdcTxId, cdcIndex))

        TestDataSource.executeQuery("SELECT * FROM ${TestDataSource.CONTRACTS_SCHEMA}.computed_contract_field_values_bookmarks").use { rs ->
            rs.next()

            assertEquals(processName, rs.getString("process_name"))
            assertEquals(cdcTxId, rs.getLong("cdc_tx_id"))
            assertEquals(cdcIndex, rs.getInt("cdc_index"))

            // make sure no more rows are saved
            assertFalse(rs.next())
        }
    }

}

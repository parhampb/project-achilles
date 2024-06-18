package com.siliconatom.achilles.computedcontractfieldprocessor.postgresrepository

import javax.sql.DataSource

data class PostgresComputedContractFieldValueBookmark(
    val cdcTxId: Long,
    val cdcIndex: Int,
)

class PostgresBookmarkRepository(
    private val dataSource: DataSource,
    tableName: String = "contracts.computed_contract_field_values_bookmarks"
) {

    private val LOAD_BOOKMARK_SQL = """
        SELECT cdc_tx_id, cdc_index
        FROM $tableName
        WHERE process_name = ?
        LIMIT 1
    """.trimIndent()

    private val SAVE_BOOKMARK_SQL = """
        INSERT INTO $tableName (process_name, cdc_tx_id, cdc_index)
            VALUES (?, ?, ?)
        ON CONFLICT (process_name) DO UPDATE
            SET cdc_tx_id = excluded.cdc_tx_id, cdc_index = excluded.cdc_index
    """.trimIndent()

    fun load(processName: String): PostgresComputedContractFieldValueBookmark {
        dataSource.connection.use { conn ->
            conn.prepareStatement(LOAD_BOOKMARK_SQL).use { stmt ->
                stmt.setString(1, processName)
                stmt.executeQuery().use { rs ->
                    if (!rs.next()) {
                        return PostgresComputedContractFieldValueBookmark(cdcTxId = 0L, cdcIndex = 0)
                    }
                    val cdcTxId = rs.getLong("cdc_tx_id")
                    val cdcIndex = rs.getInt("cdc_index")
                    return PostgresComputedContractFieldValueBookmark(cdcTxId, cdcIndex)
                }
            }
        }
    }

    fun save(processName: String, bookmark: PostgresComputedContractFieldValueBookmark) {
        dataSource.connection.use { conn ->
            conn.prepareStatement(SAVE_BOOKMARK_SQL).use { stmt ->
                stmt.setString(1, processName)
                stmt.setLong(2, bookmark.cdcTxId)
                stmt.setInt(3, bookmark.cdcIndex)

                stmt.executeUpdate()
            }
        }
    }

}

package com.siliconatom.achilles.dataingest.postgresrepository

import javax.sql.DataSource

class PostgresDataIngestBookmarkRepository(
    private val dataSource: DataSource,
    tableName: String = "data_ingest.bookmarks"
) {
    private val LOAD_BOOKMARK_SQL = """
        SELECT tx_id, event_position
        FROM $tableName
        WHERE process_name = ?
        LIMIT 1
    """.trimIndent()

    private val SAVE_BOOKMARK_SQL = """
        INSERT INTO $tableName (process_name, tx_id, event_position)
            VALUES (?, ?, ?)
        ON CONFLICT (process_name) DO UPDATE
            SET tx_id = excluded.tx_id, event_position = excluded.event_position
    """.trimIndent()

    fun load(processName: String): PostgresDataIngestBookmark {
        dataSource.connection.use { conn ->
            conn.prepareStatement(LOAD_BOOKMARK_SQL).use { stmt ->
                stmt.setString(1, processName)
                stmt.executeQuery().use { rs ->
                    if (!rs.next()) {
                        return PostgresDataIngestBookmark.createEmpty()
                    }
                    val txId = rs.getLong("tx_id")
                    val eventPosition = rs.getInt("event_position")
                    return PostgresDataIngestBookmark(txId, eventPosition)
                }
            }
        }
    }

    fun save(processName: String, bookmark: PostgresDataIngestBookmark) {
        dataSource.connection.use { conn ->
            conn.prepareStatement(SAVE_BOOKMARK_SQL).use { stmt ->
                stmt.setString(1, processName)
                stmt.setLong(2, bookmark.get().txId)
                stmt.setInt(3, bookmark.get().eventPosition)

                stmt.executeUpdate()
            }
        }
    }

}

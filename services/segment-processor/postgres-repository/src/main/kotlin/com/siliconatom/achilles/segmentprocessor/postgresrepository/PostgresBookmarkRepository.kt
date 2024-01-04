package com.siliconatom.achilles.segmentprocessor.postgresrepository

import java.sql.Timestamp
import java.time.Instant
import java.time.ZoneId
import java.util.*
import javax.sql.DataSource

data class PostgresSegmentProcessorBookmark(
    val enteredAt: Instant,
    val enteredAtTxId: Long,
)

class PostgresBookmarkRepository(
    private val dataSource: DataSource,
    tableName: String = "segment_processor.bookmarks"
) {

    private val utc = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of("UTC")))

    private val LOAD_BOOKMARK_SQL = """
        SELECT entered_at, entered_at_tx_id
        FROM $tableName
        WHERE process_name = ?
        LIMIT 1
    """.trimIndent()

    private val SAVE_BOOKMARK_SQL = """
        INSERT INTO $tableName (process_name, entered_at, entered_at_tx_id)
            VALUES (?, ?, ?)
        ON CONFLICT (process_name) DO UPDATE
            SET entered_at = excluded.entered_at, entered_at_tx_id = excluded.entered_at_tx_id
    """.trimIndent()

    fun load(processName: String): PostgresSegmentProcessorBookmark {
        dataSource.connection.use { conn ->
            conn.prepareStatement(LOAD_BOOKMARK_SQL).use { stmt ->
                stmt.setString(1, processName)
                stmt.executeQuery().use { rs ->
                    if (!rs.next()) {
                        return PostgresSegmentProcessorBookmark(enteredAt = Instant.EPOCH, enteredAtTxId = 0L)
                    }
                    val enteredAt = rs.getTimestamp("entered_at", utc).toInstant()
                    val enteredAtTxId = rs.getLong("entered_at_tx_id")
                    return PostgresSegmentProcessorBookmark(enteredAt, enteredAtTxId)
                }
            }
        }
    }

    fun save(processName: String, bookmark: PostgresSegmentProcessorBookmark) {
        dataSource.connection.use { conn ->
            conn.prepareStatement(SAVE_BOOKMARK_SQL).use { stmt ->
                stmt.setString(1, processName)
                stmt.setTimestamp(2, Timestamp.from(bookmark.enteredAt), utc)
                stmt.setLong(3, bookmark.enteredAtTxId)

                stmt.executeUpdate()
            }
        }
    }

}

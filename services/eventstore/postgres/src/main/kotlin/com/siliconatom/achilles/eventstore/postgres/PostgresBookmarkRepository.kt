package com.siliconatom.achilles.eventstore.postgres

import com.siliconatom.achilles.eventstore.api.Bookmark
import com.siliconatom.achilles.eventstore.api.BookmarkNotSupportedException
import com.siliconatom.achilles.eventstore.api.BookmarkRepository
import com.siliconatom.achilles.eventstore.api.InMemoryBookmark
import javax.sql.DataSource

class PostgresBookmarkRepository(
    private val dataSource: DataSource,
    tableName: String = "event_store.bookmarks"
): BookmarkRepository {

    private val LOAD_BOOKMARK_SQL = """
        SELECT tx_id, version
        FROM $tableName
        WHERE process_name = ?
        LIMIT 1
    """.trimIndent()

    private val SAVE_BOOKMARK_SQL = """
        INSERT INTO $tableName (process_name, tx_id, version)
            VALUES (?, ?, ?)
        ON CONFLICT (process_name) DO UPDATE
            SET tx_id = excluded.tx_id, version = excluded.version
    """.trimIndent()

    override fun load(processName: String): Bookmark {
        dataSource.connection.use { conn ->
            conn.prepareStatement(LOAD_BOOKMARK_SQL).use { stmt ->
                stmt.setString(1, processName)
                stmt.executeQuery().use { rs ->
                    if (!rs.next()) {
                        return PostgresBookmark(txId = 0, version = 0)
                    }
                    val txId = rs.getLong("tx_id")
                    val version = rs.getInt("version")
                    return PostgresBookmark(txId, version)
                }
            }
        }
    }

    override fun save(processName: String, bookmark: Bookmark) {
        if (bookmark !is PostgresBookmark) throw BookmarkNotSupportedException(bookmark)

        dataSource.connection.use { conn ->
            conn.prepareStatement(SAVE_BOOKMARK_SQL).use { stmt ->
                stmt.setString(1, processName)
                stmt.setLong(2, bookmark.txId)
                stmt.setInt(3, bookmark.version)

                stmt.executeUpdate()
            }
        }
    }
}
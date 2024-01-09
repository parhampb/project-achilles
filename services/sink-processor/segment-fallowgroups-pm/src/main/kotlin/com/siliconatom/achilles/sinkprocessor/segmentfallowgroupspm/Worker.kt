package com.siliconatom.achilles.sinkprocessor.segmentfallowgroupspm

import com.siliconatom.achilles.segmentprocessor.postgresrepository.PostgresSegmentProcessorBookmark
import io.ktor.client.*
import io.ktor.client.engine.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.runBlocking
import java.sql.Timestamp
import java.time.ZoneId
import java.util.*
import javax.sql.DataSource

class Worker(
    private val dataSource: DataSource,
    private val fallowGroupsBaseUrl: String,
    private val fallowGroupsServiceApiKey: String,
    private val apiEngine: HttpClientEngine,
    segmentGroupingKeysTableName: String = "segment_processor.grouping_key_segments",
) {

    private val utc = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of("UTC")))

    private val READ_ENTERED_SEGMENT_GROUPING_KEYS_BATCH = """
        SELECT segment_id, grouping_keys, entered_at, entered_at_tx_id
        FROM $segmentGroupingKeysTableName
        WHERE entered_at_tx_id IS NOT NULL
            AND (entered_at > ? OR (entered_at = ? AND entered_at_tx_id > ?))
        ORDER BY entered_at, entered_at_tx_id
        LIMIT ?
    """.trimIndent()

    fun process(fallowGroupId: UUID, bookmark: PostgresSegmentProcessorBookmark): PostgresSegmentProcessorBookmark? {
        val newItems = loadBatch(bookmark)
        if (newItems.isEmpty()) return null

        postResultsToFallowGroupsService(fallowGroupId, newItems)

        return newItems.last().bookmark
    }

    private fun loadBatch(bookmark: PostgresSegmentProcessorBookmark): List<SegmentGroupingKey> {
        val results = mutableListOf<SegmentGroupingKey>()
        dataSource.connection.use { conn ->
            conn.prepareStatement(READ_ENTERED_SEGMENT_GROUPING_KEYS_BATCH).use { stmt ->
                val timestamp = Timestamp.from(bookmark.enteredAt)

                stmt.setTimestamp(1, timestamp, utc)
                stmt.setTimestamp(2, timestamp, utc)
                stmt.setLong(3, bookmark.enteredAtTxId)
                stmt.setInt(4, 1000)

                stmt.executeQuery().use { rs ->

                    while (rs.next()) {
                        val segmentId = UUID.fromString(rs.getString("segment_id"))
                        val groupingKeys = rs.getString("grouping_keys")
                        val enteredAt = rs.getTimestamp("entered_at", utc).toInstant()
                        val enteredAtTxId = rs.getLong("entered_at_tx_id")

                        val rowBookmark = PostgresSegmentProcessorBookmark(enteredAt, enteredAtTxId)

                        val data = SegmentGroupingKey(segmentId, groupingKeys, rowBookmark)

                        results.add(data)
                    }
                }
            }
        }
        return results
    }

    private fun postResultsToFallowGroupsService(fallowGroupId: UUID, results: List<SegmentGroupingKey>) {
        val client = HttpClient(apiEngine) {
            install(ContentNegotiation) {
                json()
            }
        }

        results.forEach { segmentGroupingKey ->
            runBlocking {
                client.post("$fallowGroupsBaseUrl/$fallowGroupId/add") {
                    contentType(ContentType.Application.Json)
                    setBody("""{"segmentId":"${segmentGroupingKey.segmentId}","groupingKeys":${segmentGroupingKey.groupingKeys}}""")
                    header("Authorization", "Bearer $fallowGroupsServiceApiKey")
                }
            }
        }
    }

}

private data class SegmentGroupingKey(
    val segmentId: UUID,
    val groupingKeys: String,
    val bookmark: PostgresSegmentProcessorBookmark,
)

package com.siliconatom.achilles.sinkprocessor.segmentfallowgroupspm

import com.siliconatom.achilles.segmentprocessor.postgresrepository.PostgresSegmentProcessorBookmark
import io.ktor.client.*
import io.ktor.client.engine.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.runBlocking
import java.util.*
import javax.sql.DataSource

class Worker(
    private val dataSource: DataSource,
    private val fallowGroupsBaseUrl: String,
    private val fallowGroupsServiceApiKey: String,
    private val apiEngine: HttpClientEngine,
    segmentGroupingKeysTableName: String = "segment_processor.grouping_key_segments",
) {
    private val READ_ENTERED_SEGMENT_GROUPING_KEYS_BATCH = """
        SELECT cdc_tx_id, cdc_index, segment_id, grouping_keys, entered_at
        FROM $segmentGroupingKeysTableName
        WHERE cdc_tx_id IS NOT NULL
            AND (cdc_tx_id > ? OR (cdc_tx_id = ? AND cdc_index > ?))
        ORDER BY cdc_tx_id, cdc_index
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
                stmt.setLong(1, bookmark.cdcTxId)
                stmt.setLong(2, bookmark.cdcTxId)
                stmt.setInt(3, bookmark.cdcIndex)
                stmt.setInt(4, 1000)

                stmt.executeQuery().use { rs ->

                    while (rs.next()) {
                        val segmentId = UUID.fromString(rs.getString("segment_id"))
                        val groupingKeys = rs.getString("grouping_keys")
                        val cdcTxId = rs.getLong("cdc_tx_id")
                        val cdcIndex = rs.getInt("cdc_index")

                        val rowBookmark = PostgresSegmentProcessorBookmark(cdcTxId, cdcIndex)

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
                client.post("$fallowGroupsBaseUrl/api/$fallowGroupId/add") {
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

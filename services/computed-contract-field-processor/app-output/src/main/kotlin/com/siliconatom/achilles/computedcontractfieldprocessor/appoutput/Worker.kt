package com.siliconatom.achilles.computedcontractfieldprocessor.appoutput

import com.siliconatom.achilles.computedcontractfieldprocessor.postgresrepository.PostgresComputedContractFieldValueBookmark
import com.siliconatom.achilles.contract.domain.ContractFieldType
import io.ktor.client.*
import io.ktor.client.engine.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.runBlocking
import javax.sql.DataSource

class Worker(
    private val dataSource: DataSource,
    private val dataIngestBaseUrl: String,
    private val dataIngestServiceApiKey: String,
    private val apiEngine: HttpClientEngine,
    computedContractFieldValuesTableName: String = "contracts.computed_contract_field_values",
) {

    private val READ_ENTERED_SEGMENT_GROUPING_KEYS_BATCH = """
        SELECT cdc_tx_id, cdc_index, computed_contract_field_id, contract_field_type, field_value
        FROM $computedContractFieldValuesTableName
        WHERE cdc_tx_id IS NOT NULL
            AND (cdc_tx_id > ? OR (cdc_tx_id = ? AND cdc_index > ?))
        ORDER BY cdc_tx_id, cdc_index
        LIMIT ?
    """.trimIndent()

    fun process(bookmark: PostgresComputedContractFieldValueBookmark): PostgresComputedContractFieldValueBookmark? {
        val newItems = loadBatch(bookmark)
        if (newItems.isEmpty()) return null

        postResultsToDataIngestService(newItems)

        return newItems.last().bookmark
    }

    private fun loadBatch(bookmark: PostgresComputedContractFieldValueBookmark): List<ComputedContractFieldValue> {
        val results = mutableListOf<ComputedContractFieldValue>()
        dataSource.connection.use { conn ->
            conn.prepareStatement(READ_ENTERED_SEGMENT_GROUPING_KEYS_BATCH).use { stmt ->
                stmt.setLong(1, bookmark.cdcTxId)
                stmt.setLong(2, bookmark.cdcTxId)
                stmt.setInt(3, bookmark.cdcIndex)
                stmt.setInt(4, 1000)

                stmt.executeQuery().use { rs ->

                    while (rs.next()) {
                        val segmentId = rs.getString("computed_contract_field_id")

                        val fieldValueString = rs.getString("field_value")
                        val fieldType = ContractFieldType.valueOf(rs.getString("contract_field_type"))
                        val fieldValue = when (fieldType) {
                            ContractFieldType.STRING -> fieldValueString
                            ContractFieldType.INTEGER -> fieldValueString.toLong()
                            ContractFieldType.DECIMAL -> fieldValueString.toDouble()
                            ContractFieldType.BOOLEAN -> fieldValueString.toBooleanStrict()
                        }

                        val cdcTxId = rs.getLong("cdc_tx_id")
                        val cdcIndex = rs.getInt("cdc_index")

                        val rowBookmark = PostgresComputedContractFieldValueBookmark(cdcTxId, cdcIndex)

                        val data = ComputedContractFieldValue(segmentId, fieldValue, rowBookmark)

                        results.add(data)
                    }
                }
            }
        }
        return results
    }

    private fun postResultsToDataIngestService(results: List<ComputedContractFieldValue>) {
        val client = HttpClient(apiEngine) {
            install(ContentNegotiation) {
                json()
            }
        }

        results.forEach { computedContractFieldValue ->
            runBlocking {
                client.post("$dataIngestBaseUrl/api/ingest/computed") {
                    contentType(ContentType.Application.Json)
                    setBody("""{"computedContractId":"${computedContractFieldValue.computedContractFieldId}","value":${when (computedContractFieldValue.fieldValue) {
                        is String -> "\"${computedContractFieldValue.fieldValue}\""
                        else -> computedContractFieldValue.fieldValue
                    }}}""")
                    header("Authorization", dataIngestServiceApiKey)
                }
            }
        }
    }
}

private data class ComputedContractFieldValue(
    val computedContractFieldId: String,
    val fieldValue: Any,
    val bookmark: PostgresComputedContractFieldValueBookmark,
)

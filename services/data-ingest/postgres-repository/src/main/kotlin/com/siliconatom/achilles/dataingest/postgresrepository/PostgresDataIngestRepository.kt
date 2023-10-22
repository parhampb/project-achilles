package com.siliconatom.achilles.dataingest.postgresrepository

import com.siliconatom.achilles.common.TimeService
import com.siliconatom.achilles.dataingest.domain.ContractEvent
import com.siliconatom.achilles.dataingest.domain.DataIngestionRepository
import com.siliconatom.achilles.dataingest.serialiser.DataIngestSerialiser
import org.postgresql.util.PGobject
import java.security.MessageDigest
import java.sql.Timestamp
import java.time.ZoneId
import java.util.*
import javax.sql.DataSource

class PostgresDataIngestRepository(
    private val writerDataSource: DataSource,
    private val timeService: TimeService,
    tableName: String = "data_ingest.data_ingest_events"
): DataIngestionRepository {

    private val md5Hasher = MessageDigest.getInstance("MD5")
    private val utc = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of("UTC")))

    private val INSERT_INGEST_DATA_SQL = """
        INSERT INTO $tableName (tx_id, event_position, inserted_at, contract_id, payload, metadata, payload_hash)
            VALUES(txid_current(), ?, ?, ?, ?, ?, ?)
    """.trimIndent()

    override fun ingest(events: List<ContractEvent>) {
        if (events.isEmpty()) return;

        writerDataSource.connection.use { conn ->
            conn.autoCommit = false
            conn.prepareStatement(INSERT_INGEST_DATA_SQL).use { stmt ->
                events.forEachIndexed { index, event ->
                    stmt.setShort(1, (index + 1).toShort())
                    stmt.setTimestamp(2, Timestamp.from(timeService.now()), utc)
                    stmt.setObject(3, event.contractId)

                    val payloadJson = DataIngestSerialiser.encode(event.event)

                    val payload = PGobject()
                    payload.type = "json"
                    payload.value = payloadJson
                    stmt.setObject(4, payload)

                    val metadata = PGobject()
                    metadata.type = "json"
                    metadata.value = "{}"
                    stmt.setObject(5, metadata)

                    val payloadHash = md5Hasher.digest(payloadJson.encodeToByteArray())
                        .joinToString(separator = "") { byte -> "%02x".format(byte) }

                    stmt.setString(6, payloadHash)

                    stmt.addBatch()
                }

                stmt.executeBatch()
                conn.commit()
            }
        }
    }

}

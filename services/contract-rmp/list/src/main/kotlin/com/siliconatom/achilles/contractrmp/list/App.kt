package com.siliconatom.achilles.contractrmp.list

import com.siliconatom.achilles.common.serialiser.GlobalESSerialiser
import com.siliconatom.achilles.contract.domain.CONTRACT_STREAM
import com.siliconatom.achilles.contract.serialiser.ContractMetadataSerialiser
import com.siliconatom.achilles.contract.serialiser.ContractPayloadSerialiser
import com.siliconatom.achilles.eventstore.postgres.PostgresBookmark
import com.siliconatom.achilles.eventstore.postgres.PostgresBookmarkRepository
import com.siliconatom.achilles.eventstore.postgres.PostgresEventStore
import org.postgresql.ds.PGSimpleDataSource
import org.slf4j.LoggerFactory
import javax.sql.DataSource

const val PROCESS_NAME = "contract_rmp_list"
private val LOGGER = LoggerFactory.getLogger("Contract RMP List")
fun main() {
    val eventStoreDataSource = createDataSource(Environment.eventStoreDatabaseConnection)

    val metadataSerialiser = ContractMetadataSerialiser()
    val payloadSerialiser = ContractPayloadSerialiser()

    val globalSafeSerialiser = GlobalESSerialiser(
        mapOf(
            Pair(CONTRACT_STREAM, payloadSerialiser),
        ),
        mapOf(
            Pair(CONTRACT_STREAM, metadataSerialiser),
        ),
    )

    val eventStore = PostgresEventStore(
        eventStoreDataSource,
        payloadSerialiser = globalSafeSerialiser,
        metadataSerialiser = globalSafeSerialiser,
    )

    val worker = Worker<PostgresBookmark>(eventStoreDataSource)

    val bookmarkRepository = PostgresBookmarkRepository(eventStoreDataSource)

    LOGGER.info("starting rmp")

    try {
        val initialBookmark = bookmarkRepository.load(PROCESS_NAME)
        eventStore.streamFrom(initialBookmark).forEach { event ->
            worker.process(event)
            bookmarkRepository.save(PROCESS_NAME, event.bookmarkedEventEnvelope.getBookmark())
            LOGGER.info("processed bookmark: txId[${event.bookmarkedEventEnvelope.getBookmark().get().txId}] version[${event.bookmarkedEventEnvelope.getBookmark().get().version}]")
        }
    } catch (e: InterruptedException) {

    }
}

private fun createDataSource(databaseConnection: PostgresConnection): DataSource {
    val dataSource = PGSimpleDataSource()
    dataSource.setURL("jdbc:postgresql://${databaseConnection.host}/")
    dataSource.databaseName = databaseConnection.name
    dataSource.portNumbers = intArrayOf(databaseConnection.port)
    dataSource.sslMode = databaseConnection.sslMode
    dataSource.user = databaseConnection.user
    dataSource.password = databaseConnection.password

    return dataSource
}

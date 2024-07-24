package com.siliconatom.achilles.contractrmp.listcontractcomputedfield

import com.siliconatom.achilles.common.serialiser.GlobalESSerialiser
import com.siliconatom.achilles.contract.domain.COMPUTED_CONTRACT_FIELD_STREAM
import com.siliconatom.achilles.contract.serialiser.ComputedContractFieldMetadataSerialiser
import com.siliconatom.achilles.contract.serialiser.ComputedContractFieldPayloadSerialiser
import com.siliconatom.achilles.eventstore.postgres.PostgresBookmark
import com.siliconatom.achilles.eventstore.postgres.PostgresBookmarkRepository
import com.siliconatom.achilles.eventstore.postgres.PostgresEventStore
import org.postgresql.ds.PGSimpleDataSource
import org.slf4j.LoggerFactory
import javax.sql.DataSource

const val PROCESS_NAME = "contract_rmp_list_contract_computed_field"
private val LOGGER = LoggerFactory.getLogger("Contract RMP List Contract Computed Field")
fun main() {
    val eventStoreDataSource = createDataSource(Environment.eventStoreDatabaseConnection)

    val metadataSerialiser = ComputedContractFieldMetadataSerialiser()
    val payloadSerialiser = ComputedContractFieldPayloadSerialiser()

    val globalSafeSerialiser = GlobalESSerialiser(
        mapOf(
            Pair(COMPUTED_CONTRACT_FIELD_STREAM, payloadSerialiser),
        ),
        mapOf(
            Pair(COMPUTED_CONTRACT_FIELD_STREAM, metadataSerialiser),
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

    val initialBookmark = bookmarkRepository.load(PROCESS_NAME)
    eventStore.streamFrom(initialBookmark).forEach { event ->
        worker.process(event)
        bookmarkRepository.save(PROCESS_NAME, event.bookmarkedEventEnvelope.getBookmark())
        LOGGER.info("processed bookmark: txId[${event.bookmarkedEventEnvelope.getBookmark().get().txId}] version[${event.bookmarkedEventEnvelope.getBookmark().get().version}]")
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

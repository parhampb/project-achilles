package com.siliconatom.achilles.contractrmp.list

import com.siliconatom.achilles.contract.serialiser.ContractMetadataSerialiser
import com.siliconatom.achilles.contract.serialiser.ContractPayloadSerialiser
import com.siliconatom.achilles.eventstore.postgres.PostgresBookmarkRepository
import com.siliconatom.achilles.eventstore.postgres.PostgresEventStore
import org.postgresql.ds.PGSimpleDataSource

const val PROCESS_NAME = "contract_rmp_list"
fun main() {
    val databaseConnection = Environment.databaseConnection
    val dataSource = PGSimpleDataSource()
    dataSource.setURL("jdbc:postgresql://${databaseConnection.host}/")
    dataSource.databaseName = databaseConnection.name
    dataSource.portNumbers = intArrayOf(databaseConnection.port)
    dataSource.sslMode = databaseConnection.sslMode
    dataSource.user = databaseConnection.user
    dataSource.password = databaseConnection.password

    val metadataSerialiser = ContractMetadataSerialiser()
    val payloadSerialiser = ContractPayloadSerialiser()

    val eventStore = PostgresEventStore(
        dataSource,
        payloadSerialiser,
        metadataSerialiser,
    )

    val bookmarkRepository = PostgresBookmarkRepository(dataSource)

    try {
        val initialBookmark = bookmarkRepository.load(PROCESS_NAME)
        eventStore.streamFrom(initialBookmark).forEach { event ->

            bookmarkRepository.save(PROCESS_NAME, event.bookmarkedEventEnvelope.getBookmark())
        }
    } catch (e: InterruptedException) {

    }
}
package com.siliconatom.achilles.dataingest.app

import com.siliconatom.achilles.common.TimeServiceImpl
import com.siliconatom.achilles.common.http.auth.FakeAuthHandler
import com.siliconatom.achilles.contract.serialiser.ContractMetadataSerialiser
import com.siliconatom.achilles.contract.serialiser.ContractPayloadSerialiser
import com.siliconatom.achilles.dataingest.domain.DataIngestionCommandHandler
import com.siliconatom.achilles.dataingest.domain.DataIngestionContractRepository
import com.siliconatom.achilles.dataingest.http.DataIngestionController
import com.siliconatom.achilles.dataingest.http.Server
import com.siliconatom.achilles.dataingest.postgresrepository.PostgresDataIngestRepository
import com.siliconatom.achilles.eventstore.postgres.PostgresEventStore
import org.postgresql.ds.PGSimpleDataSource

fun main() {
    val databaseConnection = Environment.databaseConnection
    val dataSource = PGSimpleDataSource()
    dataSource.setURL("jdbc:postgresql://${databaseConnection.host}/")
    dataSource.databaseName = databaseConnection.name
    dataSource.portNumbers = intArrayOf(databaseConnection.port)
    dataSource.sslMode = databaseConnection.sslMode
    dataSource.user = databaseConnection.user
    dataSource.password = databaseConnection.password

    val timeService = TimeServiceImpl()

    val metadataSerialiser = ContractMetadataSerialiser()
    val payloadSerialiser = ContractPayloadSerialiser()

    val eventStore = PostgresEventStore(
        dataSource,
        payloadSerialiser,
        metadataSerialiser,
        tableName = "event_store.events",
    )
    val contractRepository = DataIngestionContractRepository(eventStore)
    val ingestionRepository = PostgresDataIngestRepository(
        writerDataSource = dataSource,
        readerDataSource = dataSource,
        timeService,
        tableName = "data_ingest.data_ingest_events",
    )

    val commandHandler = DataIngestionCommandHandler(contractRepository, ingestionRepository)

    val ingestController = DataIngestionController(
        FakeAuthHandler(),
        commandHandler,
    )

    val server = Server(
        Environment.servicePort.toUInt(),
        listOf(
            ingestController,
        )
    )

    server.startup(true)
}

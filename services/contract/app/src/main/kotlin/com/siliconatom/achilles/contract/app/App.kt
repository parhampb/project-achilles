package com.siliconatom.achilles.contract.app

import com.siliconatom.achilles.common.IdGeneratorServiceImpl
import com.siliconatom.achilles.common.TimeServiceImpl
import com.siliconatom.achilles.common.http.auth.FakeAuthHandler
import com.siliconatom.achilles.contract.domain.ContractCommandHandler
import com.siliconatom.achilles.contract.domain.ContractRepository
import com.siliconatom.achilles.contract.ktorhttp.ContractController
import com.siliconatom.achilles.contract.ktorhttp.Server
import com.siliconatom.achilles.contract.postgresreadmodel.ContractPostgresReadModel
import com.siliconatom.achilles.contract.serialiser.ContractMetadataSerialiser
import com.siliconatom.achilles.contract.serialiser.ContractPayloadSerialiser
import com.siliconatom.achilles.eventstore.postgres.PostgresEventStore
import org.postgresql.ds.PGSimpleDataSource

fun main() {
    val databaseConnection = Environment.eventStoreDatabaseConnection
    val eventStoreDataSource = PGSimpleDataSource()
    eventStoreDataSource.setURL("jdbc:postgresql://${databaseConnection.host}/")
    eventStoreDataSource.databaseName = databaseConnection.name
    eventStoreDataSource.portNumbers = intArrayOf(databaseConnection.port)
    eventStoreDataSource.sslMode = databaseConnection.sslMode
    eventStoreDataSource.user = databaseConnection.user
    eventStoreDataSource.password = databaseConnection.password

    val timeService = TimeServiceImpl()
    val idGeneratorService = IdGeneratorServiceImpl()

    val metadataSerialiser = ContractMetadataSerialiser()
    val payloadSerialiser = ContractPayloadSerialiser()

    val eventStore = PostgresEventStore(
        eventStoreDataSource,
        payloadSerialiser,
        metadataSerialiser,
        tableName = "event_store.events",
    )

    val contractRepository = ContractRepository(eventStore, timeService)
    val commandHandler = ContractCommandHandler(contractRepository, idGeneratorService)

    val contractController = ContractController(
        FakeAuthHandler(),
        commandHandler,
    )

    val server = Server(
        Environment.servicePort.toUInt(),
        listOf(
            contractController,
        )
    )

    server.startup(true)
}

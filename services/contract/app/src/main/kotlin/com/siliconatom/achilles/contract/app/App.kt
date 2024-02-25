package com.siliconatom.achilles.contract.app

import com.siliconatom.achilles.common.IdGeneratorServiceImpl
import com.siliconatom.achilles.common.TimeServiceImpl
import com.siliconatom.achilles.common.http.auth.FakeAuthHandler
import com.siliconatom.achilles.contract.domain.ComputedContractFieldRepository
import com.siliconatom.achilles.contract.domain.ContractCommandHandler
import com.siliconatom.achilles.contract.domain.ContractQueryHandler
import com.siliconatom.achilles.contract.domain.ContractRepository
import com.siliconatom.achilles.contract.ktorhttp.ContractController
import com.siliconatom.achilles.contract.ktorhttp.Server
import com.siliconatom.achilles.contract.postgresreadmodel.ContractPostgresReadModel
import com.siliconatom.achilles.contract.serialiser.ContractMetadataSerialiser
import com.siliconatom.achilles.contract.serialiser.ContractPayloadSerialiser
import com.siliconatom.achilles.eventstore.postgres.PostgresEventStore
import org.postgresql.ds.PGSimpleDataSource
import javax.sql.DataSource

fun main() {
    val eventStoreDataSource = createDataSource(Environment.eventStoreDatabaseConnection)
    val contractDataSource = createDataSource(Environment.contractDatabaseConnection)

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
    val computedContractFieldRepository = ComputedContractFieldRepository(eventStore, timeService)
    val readmodel = ContractPostgresReadModel(contractDataSource)
    val commandHandler = ContractCommandHandler(contractRepository, computedContractFieldRepository, idGeneratorService)
    val queryHandler = ContractQueryHandler(readmodel)

    val contractController = ContractController(
        FakeAuthHandler(),
        commandHandler,
        queryHandler,
    )

    val server = Server(
        Environment.servicePort.toUInt(),
        listOf(
            contractController,
        )
    )

    server.startup(true)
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

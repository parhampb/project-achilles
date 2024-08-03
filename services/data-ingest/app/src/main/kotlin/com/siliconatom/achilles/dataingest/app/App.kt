package com.siliconatom.achilles.dataingest.app

import com.siliconatom.achilles.common.TimeServiceImpl
import com.siliconatom.achilles.authentication.fakeauth.FakeAuthHandler
import com.siliconatom.achilles.contract.postgresreadmodel.ContractPostgresReadModel
import com.siliconatom.achilles.dataingest.domain.ContractValidationService
import com.siliconatom.achilles.dataingest.domain.DataIngestionCommandHandler
import com.siliconatom.achilles.dataingest.http.DataIngestionController
import com.siliconatom.achilles.dataingest.http.Server
import com.siliconatom.achilles.dataingest.postgresrepository.PostgresDataIngestRepository
import org.postgresql.ds.PGSimpleDataSource
import javax.sql.DataSource

fun main() {
    val dataIngestDataSource = createDataSource(Environment.dataIngestDatabaseConnection)
    val contractDataSource = createDataSource(Environment.contractDatabaseConnection)

    val timeService = TimeServiceImpl()

    val ingestionRepository = PostgresDataIngestRepository(
        writerDataSource = dataIngestDataSource,
        readerDataSource = dataIngestDataSource,
        timeService,
    )

    val contractsReadModel = ContractPostgresReadModel(contractDataSource)
    val contractValidationService = ContractValidationService(contractsReadModel)

    val commandHandler = DataIngestionCommandHandler(ingestionRepository, contractValidationService)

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

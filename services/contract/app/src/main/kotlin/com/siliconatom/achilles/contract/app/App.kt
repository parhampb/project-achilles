package com.siliconatom.achilles.contract.app

import com.siliconatom.achilles.authentication.auth0auth.Auth0DefaultAuthHandler
import com.siliconatom.achilles.authentication.common.Auth
import com.siliconatom.achilles.common.IdGeneratorServiceImpl
import com.siliconatom.achilles.common.TimeServiceImpl
import com.siliconatom.achilles.authentication.fakeauth.FakeAuthHandler
import com.siliconatom.achilles.common.serialiser.GlobalESSerialiser
import com.siliconatom.achilles.contract.domain.*
import com.siliconatom.achilles.contract.ktorhttp.ComputedContractFieldController
import com.siliconatom.achilles.contract.ktorhttp.ContractController
import com.siliconatom.achilles.contract.ktorhttp.Server
import com.siliconatom.achilles.contract.postgresreadmodel.ContractComputedFieldsReadModel
import com.siliconatom.achilles.contract.postgresreadmodel.ContractPostgresReadModel
import com.siliconatom.achilles.contract.serialiser.ComputedContractFieldMetadataSerialiser
import com.siliconatom.achilles.contract.serialiser.ComputedContractFieldPayloadSerialiser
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

    val metadataSerialiserContracts = ContractMetadataSerialiser()
    val payloadSerialiserContracts = ContractPayloadSerialiser()

    val metadataSerialiserComputedContractFields = ComputedContractFieldMetadataSerialiser()
    val payloadSerialiserComputedContractFields = ComputedContractFieldPayloadSerialiser()

    val serialiser = GlobalESSerialiser(
        payloadSerialisers = mapOf(
            CONTRACT_STREAM to payloadSerialiserContracts,
            COMPUTED_CONTRACT_FIELD_STREAM to payloadSerialiserComputedContractFields,
        ),
        metadataSerialisers = mapOf(
            CONTRACT_STREAM to metadataSerialiserContracts,
            COMPUTED_CONTRACT_FIELD_STREAM to metadataSerialiserComputedContractFields,
        ),
        throwOnDecoderNotFound = true,
    )

    val eventStore = PostgresEventStore(
        eventStoreDataSource,
        payloadSerialiser = serialiser,
        metadataSerialiser = serialiser,
        tableName = "event_store.events",
    )

    val contractRepository = ContractRepository(eventStore, timeService)
    val computedContractFieldRepository = ComputedContractFieldRepository(eventStore, timeService)
    val contractsReadModel = ContractPostgresReadModel(contractDataSource)
    val contractComputedFieldsReadModel = ContractComputedFieldsReadModel(contractDataSource)
    val commandHandler = ContractCommandHandler(contractRepository, computedContractFieldRepository, idGeneratorService)
    val queryHandler = ContractQueryHandler(contractsReadModel, contractComputedFieldsReadModel)

    val authHandler = createAuthHandler()

    val contractController = ContractController(
        authHandler,
        commandHandler,
        queryHandler,
    )

    val computedContractFieldController = ComputedContractFieldController(
        authHandler,
        commandHandler,
        queryHandler,
    )

    val server = Server(
        Environment.servicePort.toUInt(),
        listOf(
            contractController,
            computedContractFieldController,
        )
    )

    server.startup(true)
}

private fun createAuthHandler(): Auth {
    return if (Environment.useFakeAuth) FakeAuthHandler() else {
        Environment.auth0Config.validate()
        Auth0DefaultAuthHandler(Environment.auth0Config.signingCertificate, Environment.auth0Config.issuer)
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

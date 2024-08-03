package com.siliconatom.achilles.fallowgroups.app

import com.siliconatom.achilles.common.IdGeneratorServiceImpl
import com.siliconatom.achilles.common.TimeServiceImpl
import com.siliconatom.achilles.authentication.apiauth.ApiAuthHandler
import com.siliconatom.achilles.authentication.fakeauth.FakeAuthHandler
import com.siliconatom.achilles.eventstore.postgres.PostgresEventStore
import com.siliconatom.achilles.fallowgroups.domain.FallowGroupCommandHandler
import com.siliconatom.achilles.fallowgroups.domain.FallowGroupRepository
import com.siliconatom.achilles.fallowgroups.domain.RandomInclusionDeciderImpl
import com.siliconatom.achilles.fallowgroups.ktorhttp.FallowGroupController
import com.siliconatom.achilles.fallowgroups.ktorhttp.Server
import com.siliconatom.achilles.fallowgroups.serialiser.FallowGroupsMetadataSerialiser
import com.siliconatom.achilles.fallowgroups.serialiser.FallowGroupsPayloadSerialiser
import org.postgresql.ds.PGSimpleDataSource
import javax.sql.DataSource

fun main() {
    val eventStoreDataSource = createDataSource(Environment.eventStoreDatabaseConnection)

    val timeService = TimeServiceImpl()
    val idGeneratorService = IdGeneratorServiceImpl()

    val metadataSerialiser = FallowGroupsMetadataSerialiser()
    val payloadSerialiser = FallowGroupsPayloadSerialiser()

    val eventStore = PostgresEventStore(
        eventStoreDataSource,
        payloadSerialiser,
        metadataSerialiser,
        tableName = "event_store.events",
    )

    val randomInclusionDecider = RandomInclusionDeciderImpl()

    val fallowGroupRepository = FallowGroupRepository(eventStore, timeService, randomInclusionDecider)
    val commandHandler = FallowGroupCommandHandler(fallowGroupRepository, idGeneratorService)

    val contractController = FallowGroupController(
        FakeAuthHandler(),
        ApiAuthHandler(
            listOf(
                Environment.sinkProcessorSegmentFallowGroupsApiKey
            )
        ),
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

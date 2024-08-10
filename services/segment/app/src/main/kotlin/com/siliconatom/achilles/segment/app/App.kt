package com.siliconatom.achilles.segment.app

import com.siliconatom.achilles.common.IdGeneratorServiceImpl
import com.siliconatom.achilles.common.TimeServiceImpl
import com.siliconatom.achilles.authentication.fakeauth.FakeAuthHandler
import com.siliconatom.achilles.eventstore.postgres.PostgresEventStore
import com.siliconatom.achilles.segment.domain.SegmentCommandHandler
import com.siliconatom.achilles.segment.domain.SegmentQueryHandler
import com.siliconatom.achilles.segment.domain.SegmentRepository
import com.siliconatom.achilles.segment.ktorhttp.SegmentController
import com.siliconatom.achilles.segment.ktorhttp.Server
import com.siliconatom.achilles.segment.postgresreadmodel.SegmentPostgresReadModel
import com.siliconatom.achilles.segment.serialiser.SegmentMetadataSerialiser
import com.siliconatom.achilles.segment.serialiser.SegmentPayloadSerialiser
import org.postgresql.ds.PGSimpleDataSource
import javax.sql.DataSource

fun main() {
    val eventStoreDataSource = createDataSource(Environment.eventStoreDatabaseConnection)
    val segmentDataSource = createDataSource(Environment.segmentDatabaseConnection)

    val timeService = TimeServiceImpl()
    val idGeneratorService = IdGeneratorServiceImpl()

    val metadataSerialiser = SegmentMetadataSerialiser()
    val payloadSerialiser = SegmentPayloadSerialiser()

    val eventStore = PostgresEventStore(
        eventStoreDataSource,
        payloadSerialiser,
        metadataSerialiser,
        tableName = "event_store.events",
    )

    val contractRepository = SegmentRepository(eventStore, timeService)
    val commandHandler = SegmentCommandHandler(contractRepository, idGeneratorService, timeService)

    val segmentsReadModel = SegmentPostgresReadModel(segmentDataSource)
    val queryHandler = SegmentQueryHandler(segmentsReadModel)

    val contractController = SegmentController(
        FakeAuthHandler(),
        IdGeneratorServiceImpl(),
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

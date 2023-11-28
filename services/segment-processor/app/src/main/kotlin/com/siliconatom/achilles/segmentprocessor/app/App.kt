package com.siliconatom.achilles.segmentprocessor.app

import com.siliconatom.achilles.common.TimeServiceImpl
import com.siliconatom.achilles.common.serialiser.GlobalESSerialiser
import com.siliconatom.achilles.dataingest.postgresrepository.PostgresDataIngestBookmarkRepository
import com.siliconatom.achilles.dataingest.postgresrepository.PostgresDataIngestRepository
import com.siliconatom.achilles.eventstore.postgres.PostgresBookmark
import com.siliconatom.achilles.eventstore.postgres.PostgresEventStore
import com.siliconatom.achilles.segment.domain.SEGMENT_STREAM
import com.siliconatom.achilles.segment.serialiser.SegmentMetadataSerialiser
import com.siliconatom.achilles.segment.serialiser.SegmentPayloadSerialiser
import com.siliconatom.achilles.segmentprocessor.domain.ProcessEventCommand
import com.siliconatom.achilles.segmentprocessor.domain.CommandHandler as SegmentProcessorCommandHandler
import com.siliconatom.achilles.segmentprocessor.postgresrepository.PostgresRepository as SegmentProcessorPostgresRepository
import org.postgresql.ds.PGSimpleDataSource
import org.slf4j.LoggerFactory
import javax.sql.DataSource

const val PROCESS_NAME = "segment_processor_app"
private val LOGGER = LoggerFactory.getLogger(PROCESS_NAME)
fun main() {
    val dataSourceDataIngest = createDataSource(Environment.databaseConnectionDataIngest)
    val dataSourceEventStore = createDataSource(Environment.databaseConnectionEventStore)
    val dataSourceSegmentProcessor = createDataSource(Environment.databaseConnectionSegmentProcessor)


    val dataIngestRepository = PostgresDataIngestRepository(
        writerDataSource = dataSourceDataIngest,
        readerDataSource = dataSourceDataIngest,
        TimeServiceImpl(),
    )

    val metadataSerialiser = SegmentMetadataSerialiser()
    val payloadSerialiser = SegmentPayloadSerialiser()

    val globalSafeSerialiser = GlobalESSerialiser(
        mapOf(
            Pair(SEGMENT_STREAM, payloadSerialiser),
        ),
        mapOf(
            Pair(SEGMENT_STREAM, metadataSerialiser),
        ),
    )

    val eventStore = PostgresEventStore(
        dataSourceEventStore,
        globalSafeSerialiser,
        globalSafeSerialiser,
    )

    val segmentRepository = SegmentRepository(eventStore, PostgresBookmark(txId = 0L, version = 0))
    val segments = segmentRepository.loadAll()

    if (segments.isEmpty()) throw IllegalArgumentException("no segments found")

    LOGGER.info("starting Segment Processor")

    val segmentProcessorRepository = SegmentProcessorPostgresRepository(dataSourceSegmentProcessor)
    val commandHandler = SegmentProcessorCommandHandler(segmentProcessorRepository, *segments.toTypedArray())

    LOGGER.info("initialising customised tables")
    segments.forEach {
        if (!SegmentProcessorPostgresRepository.isSegmentTableInitialised(dataSourceSegmentProcessor, it)) {
            LOGGER.info("initialising table for ${it.id}")
            SegmentProcessorPostgresRepository.initialiseSegmentTable(dataSourceSegmentProcessor, it)
            LOGGER.info("initialised table for ${it.id}")
        }
    }
    LOGGER.info("customised tables complete")

    val dataIngestBookmarkRepo = PostgresDataIngestBookmarkRepository(dataSourceDataIngest)
    val currentBookmark = dataIngestBookmarkRepo.load(PROCESS_NAME)

    LOGGER.info("starting at bookmark: txId[${currentBookmark.txId}] eventPosition[${currentBookmark.eventPosition}]")

    dataIngestRepository.streamFrom(currentBookmark).forEach { eventEnvelope ->
        val command = ProcessEventCommand(eventEnvelope.contractId, eventEnvelope.event)
        commandHandler.handle(command)

        val newBookmark = eventEnvelope.bookmark.get()
        dataIngestBookmarkRepo.save(PROCESS_NAME, newBookmark)

        LOGGER.info("processed bookmark: txId[${newBookmark.txId}] eventPosition[${newBookmark.eventPosition}]")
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

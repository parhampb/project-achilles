package com.siliconatom.achilles.segmentprocessor.app

import com.siliconatom.achilles.common.TimeServiceImpl
import com.siliconatom.achilles.dataingest.postgresrepository.PostgresDataIngestBookmark
import com.siliconatom.achilles.dataingest.postgresrepository.PostgresDataIngestBookmarkRepository
import com.siliconatom.achilles.dataingest.postgresrepository.PostgresDataIngestRepository
import com.siliconatom.achilles.eventstore.api.StreamEnclosedEnvelope
import com.siliconatom.achilles.eventstore.postgres.PostgresBookmark
import com.siliconatom.achilles.eventstore.postgres.PostgresBookmarkRepository
import com.siliconatom.achilles.eventstore.postgres.PostgresEventStore
import com.siliconatom.achilles.segment.domain.SEGMENT_STREAM
import com.siliconatom.achilles.segment.domain.SegmentEvents
import com.siliconatom.achilles.segment.postgresreadmodel.SegmentPostgresReadModel
import com.siliconatom.achilles.segment.serialiser.SegmentMetadataSerialiser
import com.siliconatom.achilles.segment.serialiser.SegmentPayloadSerialiser
import com.siliconatom.achilles.segmentprocessor.domain.BatchProcessEventsCommand
import com.siliconatom.achilles.segmentprocessor.domain.ContractEventPayload
import com.siliconatom.achilles.segmentprocessor.domain.ResetSegmentDataCommand
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import com.siliconatom.achilles.segmentprocessor.domain.CommandHandler as SegmentProcessorCommandHandler
import com.siliconatom.achilles.segmentprocessor.postgresrepository.PostgresRepository as SegmentProcessorPostgresRepository
import org.slf4j.LoggerFactory
import java.util.UUID
import javax.sql.DataSource

const val PROCESS_NAME = "segment_processor_app"
private val LOGGER = LoggerFactory.getLogger(PROCESS_NAME)
fun main() {
    val dataSourceDataIngest = createDataSource(Environment.databaseConnectionDataIngest)
    val dataSourceSegment = createDataSource(Environment.databaseConnectionSegment)
    val dataSourceSegmentProcessor = createDataSource(Environment.databaseConnectionSegmentProcessor)
    val dataSourceEventStore = createDataSource(Environment.databaseConnectionEventStore)

    val dataIngestRepository = PostgresDataIngestRepository(
        writerDataSource = dataSourceDataIngest,
        readerDataSource = dataSourceDataIngest,
        TimeServiceImpl(),
    )

    val eventStore = PostgresEventStore(
        dataSourceEventStore,
        SegmentPayloadSerialiser(),
        SegmentMetadataSerialiser(),
    )
    val bookmarkRepository = PostgresBookmarkRepository(dataSourceEventStore)
    var eventstoreBookmark = bookmarkRepository.load(PROCESS_NAME)
    LOGGER.info("starting Segment Processor")

    val timeService = TimeServiceImpl()

    val segmentProcessorRepository = SegmentProcessorPostgresRepository(dataSourceSegmentProcessor, timeService)
    val commandHandler = SegmentProcessorCommandHandler(segmentProcessorRepository)

    val dataIngestBookmarkRepo = PostgresDataIngestBookmarkRepository(dataSourceDataIngest)

    var emptyReads = 0

    val segmentReadModel = SegmentPostgresReadModel(dataSourceSegment)
    while (true) {
        val segments = segmentReadModel.getAll()

        val eventStoreEvents = eventStore.batchReadStream(SEGMENT_STREAM, eventstoreBookmark.get(), limit = 1000u)
        val segmentIdsToReset = segmentsToReset(eventStoreEvents)
        segments.filter { segmentIdsToReset.contains(it.id) }
            .forEach {
                val command = ResetSegmentDataCommand(it)
                commandHandler.handle(command)
                dataIngestBookmarkRepo.save("$PROCESS_NAME-${it.id}", PostgresDataIngestBookmark(txId = 0, eventPosition = 0))
                LOGGER.info("data reset for segmentId[${it.id}]")
            }
        if (eventStoreEvents.isNotEmpty()) {
            eventstoreBookmark = eventStoreEvents.last().bookmarkedEventEnvelope.getBookmark().get()
            bookmarkRepository.save(PROCESS_NAME, eventstoreBookmark)
        }

        val usableSegments = segments.filter {
            it.groupingKeys.isNotEmpty() && it.constraintFields.isNotEmpty() && it.constraintRules.isNotEmpty()
        }

        usableSegments.forEach { segment ->
            val segmentProcessName = "$PROCESS_NAME-${segment.id}"

            val currentBookmark = dataIngestBookmarkRepo.load(segmentProcessName)
            LOGGER.info("batch start segmentId[${segment.id}] at bookmark: txId[${currentBookmark.txId}] eventPosition[${currentBookmark.eventPosition}]")

            val events = dataIngestRepository.batchRead(currentBookmark, limit = 500u)

            if (events.isEmpty()) {
                emptyReads++
            }

            if (events.isNotEmpty()) {
                val command = BatchProcessEventsCommand(segment, events.map {
                    ContractEventPayload(it.contractId, it.event)
                })

                commandHandler.handle(command)

                val newBookmark = events.last().bookmark.get()
                dataIngestBookmarkRepo.save(segmentProcessName, newBookmark)

                LOGGER.info("batch processed segmentId[${segment.id}] up to new bookmark: txId[${newBookmark.txId}] eventPosition[${newBookmark.eventPosition}]")

                emptyReads = 0
            }

            if (emptyReads > 100) {
                LOGGER.info("100 empty reads - sleeping for 500ms")
                Thread.sleep(500)
            }
        }
    }
}

private fun segmentsToReset(events: List<StreamEnclosedEnvelope<PostgresBookmark>>): Set<UUID> {
    return events.filter { it.bookmarkedEventEnvelope.getType() == SegmentEvents.REQUEST_SEGMENT_DATA_RESET_EVENT.name }
        .map { UUID.fromString(it.streamId) }
        .toSet()
}

private fun createDataSource(databaseConnection: PostgresConnection): DataSource {
    val config = HikariConfig()
    config.username = databaseConnection.user
    config.password = databaseConnection.password
    config.jdbcUrl = "jdbc:postgresql://${databaseConnection.host}:${databaseConnection.port}/${databaseConnection.name}"
    config.maximumPoolSize = 10
    config.validate()

    return HikariDataSource(config)
}

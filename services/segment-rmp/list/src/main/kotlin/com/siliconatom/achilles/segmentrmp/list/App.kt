package com.siliconatom.achilles.segmentrmp.list

import com.siliconatom.achilles.common.serialiser.GlobalESSerialiser
import com.siliconatom.achilles.eventstore.postgres.PostgresBookmark
import com.siliconatom.achilles.eventstore.postgres.PostgresBookmarkRepository
import com.siliconatom.achilles.eventstore.postgres.PostgresEventStore
import com.siliconatom.achilles.segment.domain.SEGMENT_STREAM
import com.siliconatom.achilles.segment.serialiser.SegmentMetadataSerialiser
import com.siliconatom.achilles.segment.serialiser.SegmentPayloadSerialiser
import org.postgresql.ds.PGSimpleDataSource
import org.slf4j.LoggerFactory
import javax.sql.DataSource

const val PROCESS_NAME = "segment_rmp_list"
private val LOGGER = LoggerFactory.getLogger("Segment RMP List")
fun main() {
    val eventStoreDataSource = createDataSource(Environment.eventStoreDatabaseConnection)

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
        eventStoreDataSource,
        payloadSerialiser = globalSafeSerialiser,
        metadataSerialiser = globalSafeSerialiser,
    )

    val worker = Worker<PostgresBookmark>(eventStoreDataSource)

    val bookmarkRepository = PostgresBookmarkRepository(eventStoreDataSource)

    LOGGER.info("starting rmp")

    try {
        val initialBookmark = bookmarkRepository.load(PROCESS_NAME)
        eventStore.streamFrom(initialBookmark).forEach { event ->
            worker.process(event)
            bookmarkRepository.save(PROCESS_NAME, event.bookmarkedEventEnvelope.getBookmark())
            LOGGER.info("processed bookmark: txId[${event.bookmarkedEventEnvelope.getBookmark().get().txId}] version[${event.bookmarkedEventEnvelope.getBookmark().get().version}]")
        }
    } catch (e: InterruptedException) {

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

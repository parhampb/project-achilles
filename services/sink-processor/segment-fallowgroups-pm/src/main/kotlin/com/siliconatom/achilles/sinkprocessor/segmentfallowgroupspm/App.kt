package com.siliconatom.achilles.sinkprocessor.segmentfallowgroupspm

import com.siliconatom.achilles.segmentprocessor.postgresrepository.PostgresBookmarkRepository
import io.ktor.client.engine.cio.*
import org.postgresql.ds.PGSimpleDataSource
import org.slf4j.LoggerFactory
import java.util.*
import javax.sql.DataSource

const val PROCESS_NAME = "sink_processor_segment_fallow_groups_pm"
private val LOGGER = LoggerFactory.getLogger(PROCESS_NAME)

fun main() {

    val segmentProcessorDataSource = createDataSource(Environment.segmentProcessorDatabaseConnection)

    val fallowGroupsBaseUrl = Environment.fallowGroupsServiceUrl
    val fallowGroupsApiKey = Environment.fallowGroupsApiKey

    val fallowGroupsId = UUID.fromString(Environment.fallowGroupId)

    val worker = Worker(
        segmentProcessorDataSource,
        fallowGroupsBaseUrl,
        fallowGroupsApiKey,
        CIO.create(),
    )

    val bookmarkRepository = PostgresBookmarkRepository(segmentProcessorDataSource)

    var currentBookmark = bookmarkRepository.load(PROCESS_NAME)

    try {
        while (true) {
            worker.process(fallowGroupsId, currentBookmark)?.let { newBookmark ->
                bookmarkRepository.save(PROCESS_NAME, newBookmark)
                currentBookmark = newBookmark
            }
            Thread.sleep(1000)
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

package com.siliconatom.achilles.computedcontractfieldprocessor.appoutput

import com.siliconatom.achilles.computedcontractfieldprocessor.postgresrepository.PostgresBookmarkRepository
import io.ktor.client.engine.cio.*
import org.postgresql.ds.PGSimpleDataSource
import org.slf4j.LoggerFactory
import javax.sql.DataSource

const val PROCESS_NAME = "computed_field_processor_app_output_pm"
private val LOGGER = LoggerFactory.getLogger(PROCESS_NAME)

fun main() {

    val contractsDataSource = createDataSource(Environment.databaseConnectionContracts)

    val fallowGroupsBaseUrl = Environment.dataIngestServiceUrl
    val fallowGroupsApiKey = Environment.dataIngestApiKey

    val worker = Worker(
        contractsDataSource,
        fallowGroupsBaseUrl,
        fallowGroupsApiKey,
        CIO.create(),
    )

    val bookmarkRepository = PostgresBookmarkRepository(contractsDataSource)

    var currentBookmark = bookmarkRepository.load(PROCESS_NAME)

    LOGGER.info("starting at bookmark[$currentBookmark]")

    try {
        while (true) {
            worker.process(currentBookmark)?.let { newBookmark ->
                bookmarkRepository.save(PROCESS_NAME, newBookmark)
                currentBookmark = newBookmark
                LOGGER.info("saving bookmark[$currentBookmark]")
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

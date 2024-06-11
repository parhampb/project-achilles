package com.siliconatom.achilles.computedcontractfieldprocessor.appinput

import com.siliconatom.achilles.common.TimeServiceImpl
import com.siliconatom.achilles.computedcontractfieldprocessor.domain.CommandHandler
import com.siliconatom.achilles.computedcontractfieldprocessor.domain.ProcessEventCommand
import com.siliconatom.achilles.computedcontractfieldprocessor.postgresrepository.PostgresRepository
import com.siliconatom.achilles.contract.postgresreadmodel.MappedComputedContractFieldPostgresReadModel
import com.siliconatom.achilles.dataingest.postgresrepository.PostgresDataIngestBookmarkRepository
import com.siliconatom.achilles.dataingest.postgresrepository.PostgresDataIngestRepository
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.slf4j.LoggerFactory
import javax.sql.DataSource

const val PROCESS_NAME = "computed_contract_field_processor_app_input"
private val LOGGER = LoggerFactory.getLogger(PROCESS_NAME)

fun main() {
    val dataSourceDataIngest = createDataSource(Environment.databaseConnectionDataIngest)
    val dataSourceContracts = createDataSource(Environment.databaseConnectionContracts)

    val timeService = TimeServiceImpl()

    val dataIngestRepository = PostgresDataIngestRepository(
        writerDataSource = dataSourceDataIngest,
        readerDataSource = dataSourceDataIngest,
        timeService,
    )

    val computedContractFieldsReadModel = MappedComputedContractFieldPostgresReadModel(dataSourceContracts)
    val computedContractFieldValues = PostgresRepository(dataSourceContracts, timeService)

    val commandHandler = CommandHandler(computedContractFieldsReadModel, computedContractFieldValues)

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
    val config = HikariConfig()
    config.username = databaseConnection.user
    config.password = databaseConnection.password
    config.jdbcUrl = "jdbc:postgresql://${databaseConnection.host}:${databaseConnection.port}/${databaseConnection.name}"
    config.maximumPoolSize = 10
    config.validate()

    return HikariDataSource(config)
}

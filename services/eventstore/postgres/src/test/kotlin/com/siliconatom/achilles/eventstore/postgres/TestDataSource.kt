package com.siliconatom.achilles.eventstore.postgres

import org.flywaydb.core.Flyway
import org.flywaydb.core.api.configuration.FluentConfiguration
import org.postgresql.ds.PGSimpleDataSource
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName
import java.sql.ResultSet
import javax.sql.DataSource

object TestDataSource {

    const val EVENTSTORE_SCHEMA = "event_store"
    const val ALT_EVENTSTORE_SCHEMA = "alternative_schema"

    private val testContainer = PostgreSQLContainer(DockerImageName.parse("postgres:15-alpine"))
    private var dataSource: DataSource? = null
    private val flyways = mutableListOf<Flyway>()

    fun prepare(): DataSource {
        if (dataSource == null) {
            dataSource = getDataSource()

            flyways.add(getFlyway(EVENTSTORE_SCHEMA, "/database-eventstore-postgres"))
            flyways.add(getFlyway(ALT_EVENTSTORE_SCHEMA, "/test-database-eventstore-postgres"))
        }

        flyways.forEach { it.clean() }

        flyways.forEach { it.migrate() }

        return dataSource!!
    }

    fun executeQuery(query: String): ResultSet {
        if (dataSource == null) {
            throw IllegalStateException("call prepare() first before executing queries")
        }

        return dataSource!!.connection.prepareStatement(query).executeQuery()
    }

    fun executeUpdate(query: String) {
        if (dataSource == null) {
            throw IllegalStateException("call prepare() first before executing queries")
        }

        dataSource!!.connection.prepareStatement(query).executeUpdate()
    }

    fun getCurrentMaxTxId(): Long {
        if (dataSource == null) {
            throw IllegalStateException("call prepare() first before executing queries")
        }

        dataSource!!.connection.use { conn ->
            conn.autoCommit = false
            conn.prepareStatement("SELECT txid_current()").use { stmt ->
                stmt.executeQuery().use { rs ->
                    if (!rs.next()) {
                        throw IllegalStateException("no transaction ids found")
                    }

                    val transactionId = rs.getLong(1)
                    conn.commit()

                    return transactionId
                }
            }
        }
    }

    private fun getFlyway(schema: String, location: String): Flyway {
        val config = FluentConfiguration()
        config.dataSource(dataSource)
        config.schemas(schema)
        config.locations(location)
        config.cleanDisabled(false)
        return Flyway(config)
    }

    private fun getDataSource(): DataSource {
        return if (System.getenv("DB_PROVIDED")?.toBooleanStrictOrNull() != null)
            getDatabaseDataSource()
        else getTestContainerDataSource()
    }

    private fun getDatabaseDataSource(): DataSource {
        val dataSource = PGSimpleDataSource()
        dataSource.setURL("jdbc:postgresql://${System.getenv("DB_HOST")}/")
        dataSource.databaseName = System.getenv("DB_INSTANCE")
        dataSource.portNumbers = intArrayOf(System.getenv("DB_PORT").toInt())
        dataSource.user = System.getenv("DB_USER")
        dataSource.password = System.getenv("DB_PASSWORD")

        return dataSource
    }

    private fun getTestContainerDataSource(): DataSource {
        testContainer.start()
        val dataSource = PGSimpleDataSource()
        dataSource.setURL(testContainer.jdbcUrl)
        dataSource.user = testContainer.username
        dataSource.password = testContainer.password
        return dataSource
    }

}
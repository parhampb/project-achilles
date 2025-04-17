package com.kortexium.common.database

import org.flywaydb.core.Flyway
import org.flywaydb.core.api.configuration.FluentConfiguration
import org.postgresql.ds.PGSimpleDataSource
import org.testcontainers.containers.CockroachContainer
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName
import java.sql.ResultSet
import javax.sql.DataSource

class TestDataSource(
    private val sqlSources: List<SqlSource>,
) {
    companion object {
        val dataSource = getPostgresTestContainerDataSource()

        private fun getCockroachTestContainerDataSource(): DataSource {
            val testContainer = CockroachContainer(DockerImageName.parse("cockroachdb/cockroach:latest-v25.1"))
            testContainer.start()

            val dataSource = PGSimpleDataSource()
            dataSource.setURL(testContainer.jdbcUrl)
            dataSource.user = testContainer.username
            dataSource.password = testContainer.password

            dataSource.connection

            return dataSource
        }

        private fun getPostgresTestContainerDataSource(): DataSource {
            val testContainer = PostgreSQLContainer(DockerImageName.parse("postgres:17-alpine"))
            testContainer.start()

            val dataSource = PGSimpleDataSource()
            dataSource.setURL(testContainer.jdbcUrl)
            dataSource.user = testContainer.username
            dataSource.password = testContainer.password

            dataSource.connection

            return dataSource
        }
    }

    private val flyways = buildList<Flyway> {
        sqlSources.forEach {
            add(getFlyway(it.schema, it.directory))
        }
    }

    fun reset() {
        flyways.forEach { it.clean() }
        flyways.forEach { it.migrate() }
    }

    fun executeQuery(query: String): ResultSet {
        return dataSource.connection.prepareStatement(query).executeQuery()
    }

    fun executeUpdate(query: String) {
        dataSource.connection.prepareStatement(query).executeUpdate()
    }

    fun getCurrentMaxTxId(): Long {
        dataSource.connection.use { conn ->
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
}



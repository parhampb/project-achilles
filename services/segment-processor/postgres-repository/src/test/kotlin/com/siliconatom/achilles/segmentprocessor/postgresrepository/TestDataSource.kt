package com.siliconatom.achilles.segmentprocessor.postgresrepository

import org.postgresql.ds.PGSimpleDataSource
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName
import java.sql.ResultSet
import javax.sql.DataSource

object TestDataSource {
    private val testContainer = PostgreSQLContainer(DockerImageName.parse("postgres:15-alpine"))
    private var dataSource: DataSource? = null

    fun prepare(): DataSource {
        if (dataSource == null) {
            dataSource = getTestContainerDataSource()
        }

        recreateSchema()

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

    private fun getTestContainerDataSource(): DataSource {
        testContainer.start()
        val dataSource = PGSimpleDataSource()
        dataSource.setURL(testContainer.jdbcUrl)
        dataSource.user = testContainer.username
        dataSource.password = testContainer.password
        return dataSource
    }

    private fun recreateSchema() {
        executeUpdate("""
            DROP SCHEMA IF EXISTS $SEGMENT_PROCESSOR_SCHEMA CASCADE;
            CREATE SCHEMA $SEGMENT_PROCESSOR_SCHEMA;
        """.trimIndent())
    }

}
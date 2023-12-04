package com.siliconatom.achilles.segmentprocessor.postgresrepository

import com.siliconatom.achilles.contract.domain.ContractFieldType
import com.siliconatom.achilles.segment.domain.Segment
import com.siliconatom.achilles.segment.domain.SegmentConfiguration
import com.siliconatom.achilles.segmentprocessor.domain.SegmentDataProcessorRepository
import java.sql.SQLException
import java.util.UUID
import javax.sql.DataSource

const val SEGMENT_PROCESSOR_SCHEMA = "segment_processor"
class PostgresRepository(
    private val dataSource: DataSource,
): SegmentDataProcessorRepository {

    private val LOAD_SQL = """
        SELECT %s
        FROM $SEGMENT_PROCESSOR_SCHEMA."%s"
        WHERE %s
        LIMIT 1
    """.trimIndent()

    private val PROGRESS_SQL = """
        INSERT INTO $SEGMENT_PROCESSOR_SCHEMA."%s" (%s, %s, __is_complete, __tx_version)
        VALUES (%s false, txid_current())
        ON CONFLICT ON CONSTRAINT "%s" DO UPDATE SET %s
    """.trimIndent() // in the values section, the ending comma gets added in through code before the false value

    private val SAVE_SQL = """
        INSERT INTO $SEGMENT_PROCESSOR_SCHEMA."%s" (%s, %s, __is_complete, __tx_version)
        VALUES (%s true, txid_current())
        ON CONFLICT ON CONSTRAINT "%s" DO UPDATE SET %s, __is_complete = true, __tx_version = txid_current()
    """.trimIndent() // in the values section, the ending comma gets added in through code before the false value

    override fun load(segment: Segment, groupingKeys: List<Any>): Map<String, Any> {
        val groupingKeyConstraints = segment.groupingKeys
        val constraintFields = segment.constraintFields

        val selectKeys = constraintFields.joinToString(", ") { "\"" + it.contractField.name + "\"" }
        val whereKeys = groupingKeyConstraints.joinToString(separator = "= ? AND ", postfix = "= ?") { "\"" + it.contractField.name + "\"" }
        val formattedSQL = String.format(LOAD_SQL, selectKeys, segment.id, whereKeys)

        dataSource.connection.use { conn ->
            conn.prepareStatement(formattedSQL).use { stmt ->
                var queryParameterIndex = 1
                groupingKeyConstraints.forEachIndexed { index, segmentGroupingKey ->
                    when (segmentGroupingKey.contractField.type) {
                        ContractFieldType.STRING -> stmt.setString(queryParameterIndex++, groupingKeys[index] as String)
                        ContractFieldType.INTEGER -> stmt.setLong(queryParameterIndex++, groupingKeys[index] as Long)
                        ContractFieldType.DECIMAL -> stmt.setDouble(queryParameterIndex++, groupingKeys[index] as Double)
                    }
                }

                stmt.executeQuery().use { rs ->
                    if (!rs.next()) {
                        return emptyMap()
                    }

                    val data = mutableMapOf<String, Any>()
                    constraintFields.forEach { constraintField ->
                        data[constraintField.contractField.name] = when (constraintField.contractField.type) {
                            ContractFieldType.STRING -> rs.getString(constraintField.contractField.name)
                            ContractFieldType.INTEGER -> rs.getLong(constraintField.contractField.name)
                            ContractFieldType.DECIMAL -> rs.getDouble(constraintField.contractField.name)
                        }
                        if (rs.wasNull()) {
                            data.remove(constraintField.contractField.name)
                        }
                    }

                    return data
                }
            }
        }
    }

    override fun progress(segment: Segment, groupingKeys: List<Any>, newFields: Map<String, Any?>) {
        val groupingKeyConstraints = segment.groupingKeys
        val constraintFields = segment.constraintFields.toList()
        val tableName = segment.id

        val actualConstraintFields = constraintFields.filter { newFields.containsKey(it.contractField.name) }
        val newFieldKeys = newFields.keys.toList()

        val groupingKeyNames = groupingKeyConstraints.joinToString(separator = ", ") { "\"" + it.contractField.name + "\"" }
        val dataKeyNames = actualConstraintFields.joinToString(", ") { "\"" + it.contractField.name + "\"" }
        val formattedSQL = String.format(
            PROGRESS_SQL,
            tableName,
            groupingKeyNames,
            dataKeyNames,
            "?, ".repeat(groupingKeyConstraints.size + actualConstraintFields.size),
            "${tableName}_pkey",
            newFieldKeys.joinToString(", ") { "\"$it\" = ?" }
        )

        dataSource.connection.use { conn ->
            conn.prepareStatement(formattedSQL).use { stmt ->
                var queryParameterIndex = 1
                groupingKeyConstraints.forEachIndexed { index, segmentGroupingKey ->
                    when (segmentGroupingKey.contractField.type) {
                        ContractFieldType.STRING -> stmt.setString(queryParameterIndex++, groupingKeys[index] as String)
                        ContractFieldType.INTEGER -> stmt.setLong(queryParameterIndex++, groupingKeys[index] as Long)
                        ContractFieldType.DECIMAL -> stmt.setDouble(queryParameterIndex++, groupingKeys[index] as Double)
                    }
                }

                actualConstraintFields.forEach { field ->
                    val fieldValue = newFields[field.contractField.name]!!
                    when (field.contractField.type) {
                        ContractFieldType.STRING -> stmt.setString(queryParameterIndex++, fieldValue as String)
                        ContractFieldType.INTEGER -> stmt.setLong(queryParameterIndex++, fieldValue as Long)
                        ContractFieldType.DECIMAL -> stmt.setDouble(queryParameterIndex++, fieldValue as Double)
                    }
                }

                newFieldKeys.forEach { key ->
                    val fieldValue = newFields[key]!!
                    when (actualConstraintFields.find { it.contractField.name == key }!!.contractField.type) {
                        ContractFieldType.STRING -> stmt.setString(queryParameterIndex++, fieldValue as String)
                        ContractFieldType.INTEGER -> stmt.setLong(queryParameterIndex++, fieldValue as Long)
                        ContractFieldType.DECIMAL -> stmt.setDouble(queryParameterIndex++, fieldValue as Double)
                    }
                }

                stmt.executeUpdate()
            }
        }
    }

    override fun save(segment: Segment, groupingKeys: List<Any>, fields: Map<String, Any?>) {
        val groupingKeyConstraints = segment.groupingKeys
        val constraintFields = segment.constraintFields.toList()
        val tableName = segment.id

        val groupingKeyNames = groupingKeyConstraints.joinToString(separator = ", ") { "\"" + it.contractField.name + "\"" }
        val dataKeyNames = constraintFields.joinToString(", ") { "\"" + it.contractField.name + "\"" }
        val constraintDataKeyNames = constraintFields.joinToString(", ") { "\"" + it.contractField.name + "\" = COALESCE(EXCLUDED.\"${it.contractField.name}\", ?)" }
        val formattedSQL = String.format(
            SAVE_SQL,
            tableName,
            groupingKeyNames,
            dataKeyNames,
            "?, ".repeat(groupingKeyConstraints.size + constraintFields.size),
            "${tableName}_pkey",
            constraintDataKeyNames
        )

        dataSource.connection.use { conn ->
            conn.prepareStatement(formattedSQL).use { stmt ->
                var queryParameterIndex = 1
                groupingKeyConstraints.forEachIndexed { index, segmentGroupingKey ->
                    when (segmentGroupingKey.contractField.type) {
                        ContractFieldType.STRING -> stmt.setString(queryParameterIndex++, groupingKeys[index] as String)
                        ContractFieldType.INTEGER -> stmt.setLong(queryParameterIndex++, groupingKeys[index] as Long)
                        ContractFieldType.DECIMAL -> stmt.setDouble(queryParameterIndex++, groupingKeys[index] as Double)
                    }
                }

                constraintFields.forEach { field ->
                    val fieldValue = fields[field.contractField.name]!!
                    when (field.contractField.type) {
                        ContractFieldType.STRING -> stmt.setString(queryParameterIndex++, fieldValue as String)
                        ContractFieldType.INTEGER -> stmt.setLong(queryParameterIndex++, fieldValue as Long)
                        ContractFieldType.DECIMAL -> stmt.setDouble(queryParameterIndex++, fieldValue as Double)
                    }
                }

                constraintFields.forEach { field ->
                    val fieldValue = fields[field.contractField.name]!!
                    when (field.contractField.type) {
                        ContractFieldType.STRING -> stmt.setString(queryParameterIndex++, fieldValue as String)
                        ContractFieldType.INTEGER -> stmt.setLong(queryParameterIndex++, fieldValue as Long)
                        ContractFieldType.DECIMAL -> stmt.setDouble(queryParameterIndex++, fieldValue as Double)
                    }
                }

                stmt.executeUpdate()
            }
        }
    }

    companion object {

        private val INITIALISE_TABLE_SQL = """
            CREATE TABLE $SEGMENT_PROCESSOR_SCHEMA."%s"
            (
                __tx_version BIGINT NOT NULL DEFAULT txid_current(),
                %s,
                __is_complete BOOLEAN NOT NULL,
                %s,
                PRIMARY KEY (%s)
            );
            CREATE INDEX ON $SEGMENT_PROCESSOR_SCHEMA."%s" (__tx_version, __is_complete);
        """.trimIndent()

        private val CHECK_TABLE_EXISTS_SQL = """
            SELECT EXISTS (
                SELECT c.* 
                FROM pg_catalog.pg_class c
                JOIN pg_catalog.pg_namespace n ON n.oid = c.relnamespace
                WHERE n.nspname = '$SEGMENT_PROCESSOR_SCHEMA'
                    AND c.relname = '%s'
                    AND c.relkind = 'r'
            )
        """.trimIndent()

        fun isSegmentTableInitialised(dataSource: DataSource, segment: Segment): Boolean {
            val tableName = segment.id
            val formattedSQL = String.format(
                CHECK_TABLE_EXISTS_SQL,
                tableName,
            )
            dataSource.connection.use { conn ->
                conn.prepareStatement(formattedSQL).use { stmt ->
                    stmt.executeQuery().use { rs ->
                        rs.next()
                        return rs.getBoolean(1)
                    }
                }
            }
        }

        fun initialiseSegmentTable(dataSource: DataSource, segment: Segment) {
            val tableName = segment.id
            val groupingKeysSQL = segment.groupingKeys.joinToString(",\n") {
                "\"" + it.contractField.name + "\" " + when(it.contractField.type) {
                    ContractFieldType.STRING -> "TEXT"
                    ContractFieldType.INTEGER -> "BIGINT"
                    ContractFieldType.DECIMAL -> "DECIMAL"
                } + " NOT NULL"
            }
            val constraintFieldsSQL = segment.constraintFields.joinToString(",\n") {
                "\"" + it.contractField.name + "\" " + when(it.contractField.type) {
                    ContractFieldType.STRING -> "TEXT"
                    ContractFieldType.INTEGER -> "BIGINT"
                    ContractFieldType.DECIMAL -> "DECIMAL"
                }
            }
            val primaryKeysSQL = segment.groupingKeys.joinToString(", ") {
                "\"" + it.contractField.name + "\""
            }

            val formattedSQL = String.format(
                INITIALISE_TABLE_SQL,
                tableName,
                groupingKeysSQL,
                constraintFieldsSQL,
                primaryKeysSQL,
                tableName,
            )

            dataSource.connection.use { conn ->
                conn.autoCommit = false
                try {
                    conn.prepareStatement(formattedSQL).use { stmt ->
                        stmt.executeUpdate()
                        conn.commit()
                    }
                } catch (e: SQLException) {
                    conn.rollback()
                    throw e
                }
            }
        }

    }
}
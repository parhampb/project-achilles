package com.siliconatom.achilles.computedcontractfieldprocessor.postgresrepository

import com.siliconatom.achilles.common.TimeService
import com.siliconatom.achilles.computedcontractfieldprocessor.domain.ComputedContractFieldValueRepository
import com.siliconatom.achilles.computedcontractfieldprocessor.domain.MappedComputedContractFieldValue
import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.contract.domain.ContractFieldType
import java.sql.Timestamp
import java.time.ZoneId
import java.util.*
import javax.sql.DataSource

class PostgresRepository(
    private val dataSource: DataSource,
    private val timeService: TimeService,
    private val tableName: String = "contracts.computed_contract_field_values",
): ComputedContractFieldValueRepository {

    private val utc = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of("UTC")))

    private fun loadComputedContractFieldValuesSql(computedContractFieldIdsSize: Int): String {
        return """
            SELECT DISTINCT ON (computed_contract_field_id) computed_contract_field_id, contract_id, contract_field_name, contract_field_type, priority, field_value
            FROM $tableName
            WHERE computed_contract_field_id IN (${
                buildString {
                    append("?")
                    repeat(computedContractFieldIdsSize - 1) {
                        append(", ?")
                    }
                }
            })
            ORDER BY computed_contract_field_id, cdc_tx_id DESC, cdc_index DESC
        """.trimIndent()
    }

    private fun saveComputedContractFieldValuesSql(computedContractFieldIdsSize: Int): String {
        return """
            INSERT INTO $tableName (cdc_tx_id, cdc_index, changed_at, computed_contract_field_id, contract_id, contract_field_name, contract_field_type, priority, field_value)
                VALUES ${
                    buildString {
                        append("(txid_current(), ?, ?, ?, ?, ?, ?, ?, ?)")
                        repeat(computedContractFieldIdsSize - 1) {
                            append(", (txid_current(), ?, ?, ?, ?, ?, ?, ?, ?)")
                        }
                    }
                }
        """.trimIndent()
    }

    override fun load(computedContractFieldIds: Set<UUID>): Set<MappedComputedContractFieldValue> {
        val results = mutableSetOf<MappedComputedContractFieldValue>()
        dataSource.connection.use { connection ->
            connection.prepareStatement(loadComputedContractFieldValuesSql(computedContractFieldIds.size)).use { stmt ->
                var index = 1
                computedContractFieldIds.forEach { fieldId ->
                    stmt.setObject(index++, fieldId)
                }

                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        val field = ContractField(
                            name = rs.getString("contract_field_name"),
                            type = ContractFieldType.valueOf(rs.getString("contract_field_type")),
                        )

                        results.add(MappedComputedContractFieldValue(
                            computedContractFieldId = UUID.fromString(rs.getString("computed_contract_field_id")),
                            contractId = UUID.fromString(rs.getString("contract_id")),
                            field = field,
                            priority = rs.getShort("priority").toUShort(),
                            value = deserialiseFromString(rs.getString("field_value"), field),
                        ))
                    }
                }
            }
        }

        return results
    }

    override fun save(updatedFieldValues: Set<MappedComputedContractFieldValue>) {
        if (updatedFieldValues.isEmpty()) return

        dataSource.connection.use { connection ->
            connection.prepareStatement(saveComputedContractFieldValuesSql(updatedFieldValues.size)).use { stmt ->
                var index = 1
                updatedFieldValues.forEachIndexed { listIndex, fieldValue ->
                    stmt.setInt(index++, listIndex + 1)
                    stmt.setTimestamp(index++, Timestamp.from(timeService.now()), utc)
                    stmt.setObject(index++, fieldValue.computedContractFieldId)
                    stmt.setObject(index++, fieldValue.contractId)
                    stmt.setString(index++, fieldValue.field.name)
                    stmt.setString(index++, fieldValue.field.type.name)
                    stmt.setShort(index++, fieldValue.priority.toShort())
                    stmt.setString(index++, fieldValue.value.toString())
                }

                stmt.executeUpdate()
            }
        }
    }

    private fun deserialiseFromString(value: String, field: ContractField): Any {
        return when (field.type) {
            ContractFieldType.STRING -> value
            ContractFieldType.INTEGER -> value.toLong()
            ContractFieldType.DECIMAL -> value.toDouble()
            ContractFieldType.BOOLEAN -> value.toBooleanStrict()
        }
    }
}

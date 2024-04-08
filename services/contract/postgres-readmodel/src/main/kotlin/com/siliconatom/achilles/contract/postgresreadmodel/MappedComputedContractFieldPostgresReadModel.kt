package com.siliconatom.achilles.contract.postgresreadmodel

import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.contract.domain.ContractFieldType
import com.siliconatom.achilles.contract.domain.MappedComputedContractField
import com.siliconatom.achilles.contract.domain.MappedComputedContractFieldRMRepository
import java.util.*
import javax.sql.DataSource

class MappedComputedContractFieldPostgresReadModel(
    private val readerDataSource: DataSource,
    private val tableName: String = "contracts.mapped_contract_computed_field_rm"
): MappedComputedContractFieldRMRepository {

    private fun getMappedFieldsSQL(contractIdsSize: Int): String {
        return """
            SELECT contract_id, contract_field_name, contract_field_type, computed_contract_field_id, priority
            FROM $tableName
            WHERE contract_id IN (${
                buildString {
                    append("?")
                    repeat(contractIdsSize - 1) {
                        append(", ?")
                    }
                }
            })
            ORDER BY priority DESC
        """
    }

    override fun getFields(contractFields: Set<UUID>): Set<MappedComputedContractField> {
        val results = mutableSetOf<MappedComputedContractField>()

        if (contractFields.isEmpty()) return results

        readerDataSource.connection.use { conn ->
            conn.prepareStatement(getMappedFieldsSQL(contractFields.size)).use { stmt ->
                contractFields.forEachIndexed { index, value ->
                    stmt.setObject(index + 1, value)
                }

                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        val computedContractFieldId = UUID.fromString(rs.getString("computed_contract_field_id"))
                        val contractId = UUID.fromString(rs.getString("contract_id"))
                        val contractFieldName = rs.getString("contract_field_name")
                        val contractFieldType = ContractFieldType.valueOf(rs.getString("contract_field_type"))
                        val priority = rs.getInt("priority").toUShort()

                        val mappedContractField = MappedComputedContractField(
                            computedContractFieldId,
                            contractId,
                            ContractField(
                                contractFieldName,
                                contractFieldType,
                            ),
                            priority,
                        )

                        results.add(mappedContractField)
                    }
                }
            }
        }

        return results
    }
}

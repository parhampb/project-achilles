package com.siliconatom.achilles.contract.postgresreadmodel

import com.siliconatom.achilles.contract.domain.*
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.util.*
import javax.sql.DataSource

class ContractComputedFieldsReadModel(
    private val readerDataSource: DataSource,
    tableName: String = "contracts.contract_computed_fields_list_rm"
): ContractComputedFieldsRMRepository {

    private val GET_CONTRACT_COMPUTED_FIELDS_SQL = """
        SELECT name, description, mapped_contract_fields
        FROM $tableName
        WHERE contract_computed_field_id = ?
        LIMIT 1
    """.trimIndent()

    private val LIST_CONTRACT_COMPUTED_FIELDS_SQL = """
        SELECT contract_computed_field_id, name, description, mapped_contract_fields
        FROM $tableName
        ORDER BY position
        OFFSET ?
        LIMIT ?
    """.trimIndent()

    override fun getContractComputedFields(computedContractFieldId: UUID): ContractComputedFields {
        readerDataSource.connection.use { conn ->
            conn.prepareStatement(GET_CONTRACT_COMPUTED_FIELDS_SQL).use { stmt ->
                stmt.setObject(1, computedContractFieldId)
                stmt.executeQuery().use { rs ->
                    if (!rs.next()) {
                        throw IllegalArgumentException()
                    }

                    val fieldsMap = Json.decodeFromString(MapSerializer(String.serializer(), ComputedContractField.serializer()), rs.getString("mapped_contract_fields"))
                    val fields = fieldsMap.values.toSet()

                    return ContractComputedFields(
                        computedContractFieldId,
                        rs.getString("name"),
                        rs.getString("description"),
                        fields,
                    )
                }
            }
        }
    }

    override fun listContractComputedFields(filter: ListContractComputedFieldsQuery): List<ContractComputedFields> {
        val contractComputedFields = mutableListOf<ContractComputedFields>()
        readerDataSource.connection.use { conn ->
            conn.prepareStatement(LIST_CONTRACT_COMPUTED_FIELDS_SQL).use { stmt ->
                val skip = (filter.page - 1u) * filter.pageSize
                stmt.setInt(1, skip.toInt())
                stmt.setInt(2, filter.pageSize.toInt())
                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        val fieldsMap = Json.decodeFromString(MapSerializer(String.serializer(), ComputedContractField.serializer()), rs.getString("mapped_contract_fields"))
                        val fields = fieldsMap.values.toSet()

                        contractComputedFields.add(
                            ContractComputedFields(
                                UUID.fromString(rs.getString("contract_computed_field_id")),
                                rs.getString("name"),
                                rs.getString("description"),
                                fields,
                            )
                        )
                    }
                }
            }
        }

        return contractComputedFields
    }
}
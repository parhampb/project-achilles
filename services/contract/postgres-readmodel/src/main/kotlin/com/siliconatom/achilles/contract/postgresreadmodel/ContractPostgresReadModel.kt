package com.siliconatom.achilles.contract.postgresreadmodel

import com.siliconatom.achilles.contract.domain.Contract
import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.contract.domain.ContractRMRepository
import com.siliconatom.achilles.contract.domain.ListContractQuery
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.sql.DataSource

class ContractPostgresReadModel(
    private val readerDataSource: DataSource,
    tableName: String = "contracts.contracts_list_rm"
): ContractRMRepository {

    private val GET_CONTRACT_SQL = """
        SELECT name, description, fields
        FROM $tableName
        WHERE contract_id = ?
        LIMIT 1
    """.trimIndent()

    private val LIST_CONTRACTS_SQL = """
        SELECT contract_id, name, description, fields
        FROM $tableName
        ORDER BY position
        OFFSET ?
        LIMIT ?
    """.trimIndent()

    override fun getContract(contractId: UUID): Contract {
        readerDataSource.connection.use { conn ->
            conn.prepareStatement(GET_CONTRACT_SQL).use { stmt ->
                stmt.setObject(1, contractId)
                stmt.executeQuery().use { rs ->
                    if (!rs.next()) {
                        throw IllegalArgumentException()
                    }

                    val fieldsMap = Json.decodeFromString(MapSerializer(String.serializer(), ContractField.serializer()), rs.getString("fields"))
                    val fields = fieldsMap.values.toSet()

                    return Contract(
                        contractId,
                        rs.getString("name"),
                        rs.getString("description"),
                        fields,
                    )
                }
            }
        }
    }

    override fun listContracts(filter: ListContractQuery): List<Contract> {
        val contracts = mutableListOf<Contract>()
        readerDataSource.connection.use { conn ->
            conn.prepareStatement(LIST_CONTRACTS_SQL).use { stmt ->
                val skip = (filter.page - 1u) * filter.pageSize
                stmt.setInt(1, skip.toInt())
                stmt.setInt(2, filter.pageSize.toInt())
                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        val fieldsMap = Json.decodeFromString(MapSerializer(String.serializer(), ContractField.serializer()), rs.getString("fields"))
                        val fields = fieldsMap.values.toSet()

                        contracts.add(
                            Contract(
                                UUID.fromString(rs.getString("contract_id")),
                                rs.getString("name"),
                                rs.getString("description"),
                                fields,
                            )
                        )
                    }
                }
            }
        }

        return contracts
    }
}

package com.siliconatom.achilles.contract.postgresreadmodel

import com.siliconatom.achilles.contract.domain.Contract
import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.contract.domain.ContractRMRepository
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
}

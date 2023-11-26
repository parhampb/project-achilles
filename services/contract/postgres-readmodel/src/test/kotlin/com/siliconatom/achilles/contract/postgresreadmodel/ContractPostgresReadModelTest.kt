package com.siliconatom.achilles.contract.postgresreadmodel

import com.siliconatom.achilles.contract.domain.Contract
import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.contract.domain.ContractFieldType
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.*
import kotlin.test.assertEquals

class ContractPostgresReadModelTest {

    private lateinit var readModel: ContractPostgresReadModel

    private val contractId = UUID.randomUUID()

    @BeforeEach
    fun setup() {
        val dataSource = TestDataSource.prepare()
        readModel = ContractPostgresReadModel(dataSource)
    }

    @Test
    fun `given contract does not exist, when getContract is called, then throw IllegalArgumentException`() {
        val e = assertThrows<IllegalArgumentException> {
            readModel.getContract(contractId)
        }
    }

    @Test
    fun `given contract does exist, when getContract is called, then return Contract model`() {
        TestDataSource.executeUpdate("""
            INSERT INTO contracts.contracts_list_rm (contract_id, name, description, fields)
            VALUES ('$contractId', 'contract name', 'contract description', '{
                "fieldA":{"name":"fieldA","type":"STRING"},
                "fieldB":{"name":"fieldB","type":"DECIMAL"},
                "fieldC":{"name":"fieldC","type":"INTEGER"}
            }'::jsonb)
        """.trimIndent())

        val actual = readModel.getContract(contractId)

        val expected = Contract(
            contractId,
            "contract name",
            "contract description",
            setOf(
                ContractField("fieldA", ContractFieldType.STRING),
                ContractField("fieldB", ContractFieldType.DECIMAL),
                ContractField("fieldC", ContractFieldType.INTEGER),
            )
        )

        assertEquals(expected, actual)
    }

}
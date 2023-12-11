package com.siliconatom.achilles.contract.postgresreadmodel

import com.siliconatom.achilles.contract.domain.Contract
import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.contract.domain.ContractFieldType
import com.siliconatom.achilles.contract.domain.ListContractQuery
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

    @Test
    fun `given no contracts exist, when listContract is called, then return empty list`() {
        val filter = ListContractQuery(page = 1u, pageSize = 2u)

        val actual = readModel.listContracts(filter)

        assertEquals(emptyList(), actual)
    }

    @Test
    fun `given contracts exist, when listContract is called, then return all contracts`() {
        val contractId2 = UUID.randomUUID()
        val contractId3 = UUID.randomUUID()

        TestDataSource.executeUpdate("""
            INSERT INTO contracts.contracts_list_rm (contract_id, name, description, fields)
            VALUES ('$contractId', 'contract name', 'contract description', '{"fieldA":{"name":"fieldA","type":"STRING"}}'::jsonb),
            ('$contractId2', 'contract name', 'contract description', '{"fieldA":{"name":"fieldA","type":"STRING"}}'::jsonb),
            ('$contractId3', 'contract name', 'contract description', '{"fieldA":{"name":"fieldA","type":"STRING"}}'::jsonb)
        """.trimIndent())

        val filter = ListContractQuery(page = 1u, pageSize = 5u)

        val actual = readModel.listContracts(filter)

        val expected = listOf(
            Contract(
                contractId,
                "contract name",
                "contract description",
                setOf(ContractField("fieldA", ContractFieldType.STRING))
            ),
            Contract(
                contractId2,
                "contract name",
                "contract description",
                setOf(ContractField("fieldA", ContractFieldType.STRING))
            ),
            Contract(
                contractId3,
                "contract name",
                "contract description",
                setOf(ContractField("fieldA", ContractFieldType.STRING))
            ),
        )

        assertEquals(expected, actual)
    }

    @Test
    fun `given 3 contracts exist, when listContract is called with page 1 and page size of 2, then first 2 contracts are returned`() {
        val contractId2 = UUID.randomUUID()
        val contractId3 = UUID.randomUUID()

        TestDataSource.executeUpdate("""
            INSERT INTO contracts.contracts_list_rm (contract_id, name, description, fields)
            VALUES ('$contractId', 'contract name', 'contract description', '{"fieldA":{"name":"fieldA","type":"STRING"}}'::jsonb),
            ('$contractId2', 'contract name', 'contract description', '{"fieldA":{"name":"fieldA","type":"STRING"}}'::jsonb),
            ('$contractId3', 'contract name', 'contract description', '{"fieldA":{"name":"fieldA","type":"STRING"}}'::jsonb)
        """.trimIndent())

        val filter = ListContractQuery(page = 1u, pageSize = 2u)

        val actual = readModel.listContracts(filter)

        val expected = listOf(
            Contract(
                contractId,
                "contract name",
                "contract description",
                setOf(ContractField("fieldA", ContractFieldType.STRING))
            ),
            Contract(
                contractId2,
                "contract name",
                "contract description",
                setOf(ContractField("fieldA", ContractFieldType.STRING))
            ),
        )

        assertEquals(expected, actual)
    }

    @Test
    fun `given 3 contracts exist, when listContract is called with page 2 and page size of 2, then last contract is returned`() {
        val contractId2 = UUID.randomUUID()
        val contractId3 = UUID.randomUUID()

        TestDataSource.executeUpdate("""
            INSERT INTO contracts.contracts_list_rm (contract_id, name, description, fields)
            VALUES ('$contractId', 'contract name', 'contract description', '{"fieldA":{"name":"fieldA","type":"STRING"}}'::jsonb),
            ('$contractId2', 'contract name', 'contract description', '{"fieldA":{"name":"fieldA","type":"STRING"}}'::jsonb),
            ('$contractId3', 'contract name', 'contract description', '{"fieldA":{"name":"fieldA","type":"STRING"}}'::jsonb)
        """.trimIndent())

        val filter = ListContractQuery(page = 2u, pageSize = 2u)

        val actual = readModel.listContracts(filter)

        val expected = listOf(
            Contract(
                contractId3,
                "contract name",
                "contract description",
                setOf(ContractField("fieldA", ContractFieldType.STRING))
            ),
        )

        assertEquals(expected, actual)
    }

}

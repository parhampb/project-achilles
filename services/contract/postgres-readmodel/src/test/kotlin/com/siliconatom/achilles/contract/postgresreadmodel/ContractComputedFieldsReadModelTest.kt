package com.siliconatom.achilles.contract.postgresreadmodel

import com.siliconatom.achilles.contract.domain.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.*
import kotlin.test.assertEquals

class ContractComputedFieldsReadModelTest {

    private lateinit var readModel: ContractComputedFieldsReadModel

    private val json = Json.Default

    private val contractComputedFieldsId = UUID.randomUUID()
    private val contractComputedFieldsId2 = UUID.randomUUID()

    private val contractId1 = UUID.randomUUID().toString()
    private val contractId2 = UUID.randomUUID().toString()

    private val contractComputedFields = ContractComputedFields(
        contractComputedFieldsId,
        name = "name1",
        description = "description1",
        mappedFields = setOf(
            ComputedContractField(contractId1, ContractField("fieldA", ContractFieldType.STRING), priority = 10u),
            ComputedContractField(contractId2, ContractField("fieldB", ContractFieldType.STRING), priority = 10u),
        )
    )

    private val contractComputedFields2 = ContractComputedFields(
        contractComputedFieldsId2,
        name = "name2",
        description = "description2",
        mappedFields = setOf(
            ComputedContractField(contractId1, ContractField("fieldA", ContractFieldType.STRING), priority = 10u),
            ComputedContractField(contractId2, ContractField("fieldB", ContractFieldType.STRING), priority = 10u),
        )
    )

    @BeforeEach
    fun setUp() {
        val dataSource = TestDataSource.prepare()
        readModel = ContractComputedFieldsReadModel(dataSource)
    }

    @Test
    fun `given contract computed fields does not exist, when getContractComputedField is called, then throw IllegalArgumentException`() {
        assertThrows<IllegalArgumentException> {
            readModel.getContractComputedFields(contractComputedFieldsId)
        }
    }

    @Test
    fun `given contract computed field does exist, when getContractComputedField is called, then return contract computed field`() {
        addContractComputedFields(contractComputedFields)

        val actual = readModel.getContractComputedFields(contractComputedFieldsId)

        assertEquals(contractComputedFields, actual)
    }

    @Test
    fun `given multiple contract computed fields exist, when getContractComputedField is called with id1, then return contract computed field with id1`() {
        addContractComputedFields(contractComputedFields2)
        addContractComputedFields(contractComputedFields)

        val actual = readModel.getContractComputedFields(contractComputedFieldsId)

        assertEquals(contractComputedFields, actual)
    }

    @Test
    fun `given contract computed fields do not exist, when listComputedContractFields is called, then return an empty list`() {
        val list = readModel.listContractComputedFields(ListContractComputedFieldsQuery(page = 1u, pageSize = 1u))

        assertTrue(list.isEmpty())
    }

    @Test
    fun `given contract computed fields exist, when listComputedContractFields is called, then return all items in list`() {
        addContractComputedFields(contractComputedFields)

        val list = readModel.listContractComputedFields(ListContractComputedFieldsQuery(page = 1u, pageSize = 1u))

        assertEquals(listOf(contractComputedFields), list)
    }

    @Test
    fun `given 2 contract computed fields exist, when listComputedContractFields is called with page size of 1, then return the first contract computed field in list`() {
        addContractComputedFields(contractComputedFields)
        addContractComputedFields(contractComputedFields2)

        val list = readModel.listContractComputedFields(ListContractComputedFieldsQuery(page = 1u, pageSize = 1u))

        assertEquals(listOf(contractComputedFields), list)
    }

    @Test
    fun `given 2 contract computed fields exist, when listComputedContractFields is called with page size of 1 and page 2, then return the second contract computed field in list`() {
        addContractComputedFields(contractComputedFields)
        addContractComputedFields(contractComputedFields2)

        val list = readModel.listContractComputedFields(ListContractComputedFieldsQuery(page = 2u, pageSize = 1u))

        assertEquals(listOf(contractComputedFields2), list)
    }

    private fun addContractComputedFields(contractComputedFields: ContractComputedFields) {
        TestDataSource.executeUpdate("""
            INSERT INTO ${TestDataSource.CONTRACTS_SCHEMA}.contract_computed_fields_list_rm (contract_computed_field_id, name, description, mapped_contract_fields)
            VALUES ('${contractComputedFields.id}', '${contractComputedFields.name}', '${contractComputedFields.description}', '${buildJsonObject { 
                contractComputedFields.mappedFields.forEach { 
                    put("${it.contractId}_${it.field.name}", json.encodeToJsonElement(it))
                }    
            }}'::jsonb)
        """.trimIndent())
    }

}

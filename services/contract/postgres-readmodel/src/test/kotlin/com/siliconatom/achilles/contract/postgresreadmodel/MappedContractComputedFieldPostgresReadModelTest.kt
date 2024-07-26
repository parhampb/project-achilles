package com.siliconatom.achilles.contract.postgresreadmodel

import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.contract.domain.ContractFieldType
import com.siliconatom.achilles.contract.domain.MappedComputedContractField
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MappedContractComputedFieldPostgresReadModelTest {

    private lateinit var readModel: MappedComputedContractFieldPostgresReadModel

    private val contractIdA = UUID.randomUUID()
    private val contractIdB = UUID.randomUUID()

    private val contractFieldA = ContractField("fieldA", ContractFieldType.STRING)

    private val computedContractFieldId = UUID.randomUUID()

    private val priority: UShort = 10u

    @BeforeEach
    fun setup() {
        val dataSource = TestDataSource.prepare()
        readModel = MappedComputedContractFieldPostgresReadModel(dataSource)
    }

    @Test
    fun `given empty read model, when query for a set of contract ids, then return nothing`() {
        val mappedFields = readModel.getFields(setOf(contractIdA))

        assertTrue(mappedFields.isEmpty())
    }

    @Test
    fun `given read model with contract A, when query for contract id B, then return nothing`() {
        addComputedContractField(contractIdA, contractFieldA, computedContractFieldId, priority)

        val mappedFields = readModel.getFields(setOf(contractIdB))

        assertTrue(mappedFields.isEmpty())
    }

    @Test
    fun `given read model with contract A, when query for contract id A, then return mapped contract A`() {
        addComputedContractField(contractIdA, contractFieldA, computedContractFieldId, priority)

        val mappedFields = readModel.getFields(setOf(contractIdA))

        val expectedMappedFields = setOf(
            MappedComputedContractField(
                computedContractFieldId,
                contractIdA,
                contractFieldA,
                priority,
            ),
        )

        assertEquals(expectedMappedFields, mappedFields)
    }

    @Test
    fun `given read model with contract A and B, when query for contract id A and B and C, then only return mapped Contract A and B`() {
        val contractFieldB = ContractField("fieldB", ContractFieldType.STRING)
        val fieldBPriority: UShort = 20u

        addComputedContractField(contractIdA, contractFieldA, computedContractFieldId, priority)
        addComputedContractField(contractIdB, contractFieldB, computedContractFieldId, fieldBPriority)

        val mappedFields = readModel.getFields(setOf(contractIdA, contractIdB))

        val expectedMappedFields = setOf(
            MappedComputedContractField(
                computedContractFieldId,
                contractIdB,
                contractFieldB,
                fieldBPriority,
            ),
            MappedComputedContractField(
                computedContractFieldId,
                contractIdA,
                contractFieldA,
                priority,
            ),
        )

        assertEquals(expectedMappedFields, mappedFields)
    }

    @Test
    fun `given read model with multiple mappings for contract A, when query for contract id A, then return all mapped Contract A`() {
        val secondContractFieldA = ContractField("fieldA2", ContractFieldType.DECIMAL)
        val secondFieldPriority: UShort = 20u

        val secondComputedContractFieldId = UUID.randomUUID()

        addComputedContractField(contractIdA, contractFieldA, computedContractFieldId, priority)
        addComputedContractField(contractIdB, secondContractFieldA, secondComputedContractFieldId, secondFieldPriority)

        val mappedFields = readModel.getFields(setOf(contractIdA, contractIdB))

        val expectedMappedFields = setOf(
            MappedComputedContractField(
                secondComputedContractFieldId,
                contractIdB,
                secondContractFieldA,
                secondFieldPriority,
            ),
            MappedComputedContractField(
                computedContractFieldId,
                contractIdA,
                contractFieldA,
                priority,
            ),
        )

        assertEquals(expectedMappedFields, mappedFields)
    }

    private fun addComputedContractField(
        contractId: UUID,
        contractField: ContractField,
        computedContractFieldId: UUID,
        priority: UShort,
    ) {
        TestDataSource.executeUpdate("""
            INSERT INTO ${TestDataSource.CONTRACTS_SCHEMA}.mapped_contract_computed_field_rm (contract_id, contract_field_name, contract_field_type, computed_contract_field_id, priority)
            VALUES ('$contractId', '${contractField.name}', '${contractField.type.name}', '$computedContractFieldId', $priority)
        """.trimIndent())
    }

}

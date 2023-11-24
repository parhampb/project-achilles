package com.siliconatom.achilles.contractrmp.list

import com.siliconatom.achilles.contract.domain.*
import com.siliconatom.achilles.eventstore.api.InMemoryBookmark
import com.siliconatom.achilles.eventstore.api.PersistedEventEnvelope
import com.siliconatom.achilles.eventstore.api.StreamEnclosedEnvelope
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.sql.SQLException
import java.util.*
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class WorkerTest {

    private lateinit var worker: Worker<Int>

    private val contractId = UUID.randomUUID()

    @BeforeEach
    fun setup() {
        val dataSource = TestDataSource.prepare()
        worker = Worker(dataSource)
    }

    @Test
    fun `given no event, when non contract event provided, then do nothing`() {
        val nonContractEvent = StreamEnclosedEnvelope(
            "streamType",
            "streamId",
            PersistedEventEnvelope(InMemoryBookmark(position = 1), "eventType", version = 1u, "payload"),
        )
        worker.process(nonContractEvent)

        TestDataSource.executeQuery("""
            SELECT contract_id, name, description, fields
            FROM contracts.contracts_list_rm
        """.trimIndent()).use { rs ->
            assertFalse(rs.next())
        }
    }

    @Test
    fun `given no event, when created CREATE_CONTRACT_EVENT provided, then add in row with empty fields column`() {
        val event = StreamEnclosedEnvelope(
            CONTRACT_STREAM,
            contractId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                ContractEvents.CREATE_CONTRACT_EVENT.name,
                version = 1u,
                ContractCreatedEvent(name = "contract name", description = "contract description"),
            ),
        )

        worker.process(event)

        TestDataSource.executeQuery("""
            SELECT contract_id, name, description, fields
            FROM contracts.contracts_list_rm
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(contractId.toString(), rs.getString("contract_id"))
            assertEquals("contract name", rs.getString("name"))
            assertEquals("contract description", rs.getString("description"))
            assertEquals("{}", rs.getString("fields"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given created contract, when duplicate CREATE_CONTRACT_EVENT provided, then throw SQLException`() {
        TestDataSource.executeUpdate("""
            INSERT INTO contracts.contracts_list_rm (contract_id, name, description, fields)
            VALUES ('$contractId', 'contract name', 'contract description', '{}'::jsonb)
        """.trimIndent())

        val event = StreamEnclosedEnvelope(
            CONTRACT_STREAM,
            contractId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                ContractEvents.CREATE_CONTRACT_EVENT.name,
                version = 1u,
                ContractCreatedEvent(name = "contract name 2", description = "contract description 2"),
            ),
        )

        val e = assertThrows<SQLException> {
            worker.process(event)
        }

        TestDataSource.executeQuery("""
            SELECT contract_id, name, description, fields
            FROM contracts.contracts_list_rm
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(contractId.toString(), rs.getString("contract_id"))
            assertEquals("contract name", rs.getString("name"))
            assertEquals("contract description", rs.getString("description"))
            assertEquals("{}", rs.getString("fields"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given created contract, when CONTRACT_FIELDS_ADDED_EVENT provided, then update the fields column`() {
        TestDataSource.executeUpdate("""
            INSERT INTO contracts.contracts_list_rm (contract_id, name, description, fields)
            VALUES ('$contractId', 'contract name', 'contract description', '{}'::jsonb)
        """.trimIndent())

        val event = StreamEnclosedEnvelope(
            CONTRACT_STREAM,
            contractId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                ContractEvents.CONTRACT_FIELDS_ADDED_EVENT.name,
                version = 2u,
                ContractFieldsAddedEvent(setOf(ContractField(name = "fieldA", ContractFieldType.STRING))),
            ),
        )

        worker.process(event)

        TestDataSource.executeQuery("""
            SELECT contract_id, name, description, fields
            FROM contracts.contracts_list_rm
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(contractId.toString(), rs.getString("contract_id"))
            assertEquals("contract name", rs.getString("name"))
            assertEquals("contract description", rs.getString("description"))
            assertEquals(mapOf(Pair("fieldA", ContractField("fieldA", ContractFieldType.STRING))), Json.decodeFromString(
                MapSerializer(String.serializer(), ContractField.serializer()),
                rs.getString("fields")),
            )

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given contract with field, when duplicate CONTRACT_FIELDS_ADDED_EVENT provided, then do nothing`() {
        TestDataSource.executeUpdate("""
            INSERT INTO contracts.contracts_list_rm (contract_id, name, description, fields)
            VALUES ('$contractId', 'contract name', 'contract description', '{"fieldA":{"name":"fieldA","type":"STRING"}}'::jsonb)
        """.trimIndent())

        val event = StreamEnclosedEnvelope(
            CONTRACT_STREAM,
            contractId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                ContractEvents.CONTRACT_FIELDS_ADDED_EVENT.name,
                version = 2u,
                ContractFieldsAddedEvent(setOf(ContractField(name = "fieldA", ContractFieldType.STRING))),
            ),
        )

        worker.process(event)

        TestDataSource.executeQuery("""
            SELECT contract_id, name, description, fields
            FROM contracts.contracts_list_rm
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(contractId.toString(), rs.getString("contract_id"))
            assertEquals("contract name", rs.getString("name"))
            assertEquals("contract description", rs.getString("description"))
            assertEquals(mapOf(Pair("fieldA", ContractField("fieldA", ContractFieldType.STRING))), Json.decodeFromString(
                MapSerializer(String.serializer(), ContractField.serializer()),
                rs.getString("fields")),
            )

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given created contract, when multiple fields in CONTRACT_FIELDS_ADDED_EVENT provided, then add all events`() {
        TestDataSource.executeUpdate("""
            INSERT INTO contracts.contracts_list_rm (contract_id, name, description, fields)
            VALUES ('$contractId', 'contract name', 'contract description', '{}'::jsonb)
        """.trimIndent())

        val event = StreamEnclosedEnvelope(
            CONTRACT_STREAM,
            contractId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                ContractEvents.CONTRACT_FIELDS_ADDED_EVENT.name,
                version = 2u,
                ContractFieldsAddedEvent(setOf(
                    ContractField(name = "fieldA", ContractFieldType.STRING),
                    ContractField(name = "fieldB", ContractFieldType.DECIMAL),
                )),
            ),
        )

        worker.process(event)

        TestDataSource.executeQuery("""
            SELECT contract_id, name, description, fields
            FROM contracts.contracts_list_rm
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(contractId.toString(), rs.getString("contract_id"))
            assertEquals("contract name", rs.getString("name"))
            assertEquals("contract description", rs.getString("description"))
            assertEquals(
                mapOf(
                    Pair("fieldA", ContractField("fieldA", ContractFieldType.STRING)),
                    Pair("fieldB", ContractField("fieldB", ContractFieldType.DECIMAL)),
                ),
                Json.decodeFromString(
                    MapSerializer(String.serializer(), ContractField.serializer()),
                    rs.getString("fields")
                ),
            )
            assertFalse(rs.next())
        }
    }

    @Test
    fun `given contract with fields, when CONTRACT_FIELDS_REMOVED_EVENT provided, then remove from fields column`() {
        TestDataSource.executeUpdate("""
            INSERT INTO contracts.contracts_list_rm (contract_id, name, description, fields)
            VALUES ('$contractId', 'contract name', 'contract description', '{"fieldA":{"name":"fieldA","type":"STRING"}}'::jsonb)
        """.trimIndent())

        val event = StreamEnclosedEnvelope(
            CONTRACT_STREAM,
            contractId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                ContractEvents.CONTRACT_FIELDS_REMOVED_EVENT.name,
                version = 1u,
                ContractFieldsRemovedEvent(setOf(ContractField(name = "fieldA", ContractFieldType.STRING))),
            ),
        )

        worker.process(event)

        TestDataSource.executeQuery("""
            SELECT contract_id, name, description, fields
            FROM contracts.contracts_list_rm
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(contractId.toString(), rs.getString("contract_id"))
            assertEquals("contract name", rs.getString("name"))
            assertEquals("contract description", rs.getString("description"))
            assertEquals("{}", rs.getString("fields"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given contract with fields, when CONTRACT_FIELDS_REMOVED_EVENT with multiple fields provided, then remove all keys from fields column`() {
        TestDataSource.executeUpdate("""
            INSERT INTO contracts.contracts_list_rm (contract_id, name, description, fields)
            VALUES ('$contractId', 'contract name', 'contract description', '{
                "fieldA":{"name":"fieldA","type":"STRING"},
                "fieldB":{"name":"fieldB","type":"DECIMAL"},
                "fieldC":{"name":"fieldC","type":"INTEGER"}
            }'::jsonb)
        """.trimIndent())

        val event = StreamEnclosedEnvelope(
            CONTRACT_STREAM,
            contractId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                ContractEvents.CONTRACT_FIELDS_REMOVED_EVENT.name,
                version = 1u,
                ContractFieldsRemovedEvent(setOf(
                    ContractField(name = "fieldA", ContractFieldType.STRING),
                    ContractField(name = "fieldC", ContractFieldType.INTEGER),
                )),
            ),
        )

        worker.process(event)

        TestDataSource.executeQuery("""
            SELECT contract_id, name, description, fields
            FROM contracts.contracts_list_rm
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(contractId.toString(), rs.getString("contract_id"))
            assertEquals("contract name", rs.getString("name"))
            assertEquals("contract description", rs.getString("description"))
            assertEquals(
                mapOf(
                    Pair("fieldB", ContractField("fieldB", ContractFieldType.DECIMAL)),
                ),
                Json.decodeFromString(
                    MapSerializer(String.serializer(), ContractField.serializer()),
                    rs.getString("fields")
                ),
            )

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given contract with no fields, when CONTRACT_FIELDS_REMOVED_EVENT provided, then do nothing`() {
        TestDataSource.executeUpdate("""
            INSERT INTO contracts.contracts_list_rm (contract_id, name, description, fields)
            VALUES ('$contractId', 'contract name', 'contract description', '{}'::jsonb)
        """.trimIndent())

        val event = StreamEnclosedEnvelope(
            CONTRACT_STREAM,
            contractId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                ContractEvents.CONTRACT_FIELDS_REMOVED_EVENT.name,
                version = 1u,
                ContractFieldsRemovedEvent(setOf(ContractField(name = "fieldA", ContractFieldType.STRING))),
            ),
        )

        worker.process(event)

        TestDataSource.executeQuery("""
            SELECT contract_id, name, description, fields
            FROM contracts.contracts_list_rm
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(contractId.toString(), rs.getString("contract_id"))
            assertEquals("contract name", rs.getString("name"))
            assertEquals("contract description", rs.getString("description"))
            assertEquals("{}", rs.getString("fields"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given contract with fields, when CONTRACT_FIELDS_RENAMED_EVENT provided, then rename the key within fields column`() {
        TestDataSource.executeUpdate("""
            INSERT INTO contracts.contracts_list_rm (contract_id, name, description, fields)
            VALUES ('$contractId', 'contract name', 'contract description', '{"fieldA":{"name":"fieldA","type":"STRING"}}'::jsonb)
        """.trimIndent())

        val event = StreamEnclosedEnvelope(
            CONTRACT_STREAM,
            contractId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                ContractEvents.CONTRACT_FIELDS_RENAMED_EVENT.name,
                version = 1u,
                ContractFieldsRenamedEvent(setOf(
                    RenamedField(
                        from = ContractField(name = "fieldA", ContractFieldType.STRING),
                        to = ContractField(name = "fieldB", ContractFieldType.STRING),
                    )
                )),
            ),
        )

        worker.process(event)

        TestDataSource.executeQuery("""
            SELECT contract_id, name, description, fields
            FROM contracts.contracts_list_rm
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(contractId.toString(), rs.getString("contract_id"))
            assertEquals("contract name", rs.getString("name"))
            assertEquals("contract description", rs.getString("description"))
            assertEquals(
                mapOf(
                    Pair("fieldB", ContractField("fieldB", ContractFieldType.STRING)),
                ),
                Json.decodeFromString(
                    MapSerializer(String.serializer(), ContractField.serializer()),
                    rs.getString("fields")
                ),
            )

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given contract with fields, when CONTRACT_FIELDS_RENAMED_EVENT with multiple fields provided, then rename all keys within fields column`() {
        TestDataSource.executeUpdate("""
            INSERT INTO contracts.contracts_list_rm (contract_id, name, description, fields)
            VALUES ('$contractId', 'contract name', 'contract description', '{
                "fieldA":{"name":"fieldA","type":"STRING"},
                "fieldB":{"name":"fieldB","type":"DECIMAL"},
                "fieldC":{"name":"fieldC","type":"INTEGER"}
            }'::jsonb)
        """.trimIndent())

        val event = StreamEnclosedEnvelope(
            CONTRACT_STREAM,
            contractId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                ContractEvents.CONTRACT_FIELDS_RENAMED_EVENT.name,
                version = 1u,
                ContractFieldsRenamedEvent(setOf(
                    RenamedField(
                        from = ContractField(name = "fieldA", ContractFieldType.STRING),
                        to = ContractField(name = "fieldD", ContractFieldType.STRING),
                    ),
                    RenamedField(
                        from = ContractField(name = "fieldC", ContractFieldType.INTEGER),
                        to = ContractField(name = "fieldE", ContractFieldType.INTEGER),
                    ),
                )),
            ),
        )

        worker.process(event)

        TestDataSource.executeQuery("""
            SELECT contract_id, name, description, fields
            FROM contracts.contracts_list_rm
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(contractId.toString(), rs.getString("contract_id"))
            assertEquals("contract name", rs.getString("name"))
            assertEquals("contract description", rs.getString("description"))
            assertEquals(
                mapOf(
                    Pair("fieldD", ContractField("fieldD", ContractFieldType.STRING)),
                    Pair("fieldB", ContractField("fieldB", ContractFieldType.DECIMAL)),
                    Pair("fieldE", ContractField("fieldE", ContractFieldType.INTEGER)),
                ),
                Json.decodeFromString(
                    MapSerializer(String.serializer(), ContractField.serializer()),
                    rs.getString("fields")
                ),
            )

            assertFalse(rs.next())
        }
    }

}
package com.siliconatom.achilles.segmentrmp.list

import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.contract.domain.ContractFieldType
import com.siliconatom.achilles.segment.domain.*
import com.siliconatom.achilles.eventstore.api.InMemoryBookmark
import com.siliconatom.achilles.eventstore.api.PersistedEventEnvelope
import com.siliconatom.achilles.eventstore.api.StreamEnclosedEnvelope
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.sql.ResultSet
import java.sql.SQLException
import java.util.*
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class WorkerTest {

    private lateinit var worker: Worker<Int>

    private val segmentId = UUID.randomUUID()

    @BeforeEach
    fun setup() {
        val dataSource = TestDataSource.prepare()
        worker = Worker(dataSource)
    }

    @Test
    fun `given no event, when non segment event provided, then do nothing`() {
        val nonContractEvent = StreamEnclosedEnvelope(
            "streamType",
            "streamId",
            PersistedEventEnvelope(InMemoryBookmark(position = 1), "eventType", version = 1u, "payload"),
        )
        worker.process(nonContractEvent)

        getAllSegmentsFromTable().use { rs ->
            assertFalse(rs.next())
        }
    }

    @Test
    fun `given no event, when CREATE_SEGMENT_EVENT provided, then add in row with empty fields column`() {
        val event = StreamEnclosedEnvelope(
            SEGMENT_STREAM,
            segmentId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                SegmentEvents.CREATE_SEGMENT_EVENT.name,
                version = 1u,
                SegmentCreatedEvent(name = "segment name", description = "segment description"),
            ),
        )

        worker.process(event)

        getAllSegmentsFromTable().use { rs ->
            rs.next()

            assertEquals(segmentId.toString(), rs.getString("segment_id"))
            assertEquals("segment name", rs.getString("name"))
            assertEquals("segment description", rs.getString("description"))
            assertEquals("[]", rs.getString("grouping_keys"))
            assertEquals("{}", rs.getString("entry_constraint_fields"))
            assertEquals("{}", rs.getString("exit_constraint_fields"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given created segment, when duplicate CREATE_SEGMENT_EVENT provided, then throw SQLException`() {
        givenSegment()

        val event = StreamEnclosedEnvelope(
            SEGMENT_STREAM,
            segmentId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                SegmentEvents.CREATE_SEGMENT_EVENT.name,
                version = 1u,
                SegmentCreatedEvent(name = "segment name 2", description = "segment description 2"),
            ),
        )

        val e = assertThrows<SQLException> {
            worker.process(event)
        }

        getAllSegmentsFromTable().use { rs ->
            rs.next()

            assertEquals(segmentId.toString(), rs.getString("segment_id"))
            assertEquals("segment name", rs.getString("name"))
            assertEquals("segment description", rs.getString("description"))
            assertEquals("[]", rs.getString("grouping_keys"))
            assertEquals("{}", rs.getString("entry_constraint_fields"))
            assertEquals("{}", rs.getString("exit_constraint_fields"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given created segment, when GROUPING_KEY_ADDED_EVENT provided, then update the grouping keys column`() {
        givenSegment()

        val event = StreamEnclosedEnvelope(
            SEGMENT_STREAM,
            segmentId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                SegmentEvents.GROUPING_KEY_ADDED_EVENT.name,
                version = 2u,
                SegmentGroupingKeyAddedEvent(listOf(
                    SegmentGroupingKey(ContractField(name = "fieldA", ContractFieldType.STRING)),
                )),
            ),
        )

        worker.process(event)

        getAllSegmentsFromTable().use { rs ->
            rs.next()

            assertEquals(segmentId.toString(), rs.getString("segment_id"))
            assertEquals("segment name", rs.getString("name"))
            assertEquals("segment description", rs.getString("description"))
            assertEquals(listOf(ContractField("fieldA", ContractFieldType.STRING)), Json.decodeFromString(
                ListSerializer(ContractField.serializer()),
                rs.getString("grouping_keys")),
            )
            assertEquals("{}", rs.getString("entry_constraint_fields"))
            assertEquals("{}", rs.getString("exit_constraint_fields"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given segment with grouping key, when duplicate GROUPING_KEY_ADDED_EVENT provided, then do nothing`() {
        givenSegment(
            groupingKeys = """[{"name":"fieldA","type":"STRING"}]"""
        )

        val event = StreamEnclosedEnvelope(
            SEGMENT_STREAM,
            segmentId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                SegmentEvents.GROUPING_KEY_ADDED_EVENT.name,
                version = 2u,
                SegmentGroupingKeyAddedEvent(listOf(
                    SegmentGroupingKey(ContractField(name = "fieldA", ContractFieldType.STRING)),
                )),
            ),
        )

        worker.process(event)

        getAllSegmentsFromTable().use { rs ->
            rs.next()

            assertEquals(segmentId.toString(), rs.getString("segment_id"))
            assertEquals("segment name", rs.getString("name"))
            assertEquals("segment description", rs.getString("description"))
            assertEquals(listOf(ContractField("fieldA", ContractFieldType.STRING)), Json.decodeFromString(
                ListSerializer(ContractField.serializer()),
                rs.getString("grouping_keys")),
            )
            assertEquals("{}", rs.getString("entry_constraint_fields"))
            assertEquals("{}", rs.getString("exit_constraint_fields"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given created segment, when multiple fields in GROUPING_KEY_ADDED_EVENT provided, then add all events`() {
        givenSegment()

        val event = StreamEnclosedEnvelope(
            SEGMENT_STREAM,
            segmentId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                SegmentEvents.GROUPING_KEY_ADDED_EVENT.name,
                version = 2u,
                SegmentGroupingKeyAddedEvent(listOf(
                    SegmentGroupingKey(ContractField(name = "fieldA", ContractFieldType.STRING)),
                    SegmentGroupingKey(ContractField(name = "fieldB", ContractFieldType.DECIMAL)),
                )),
            ),
        )

        worker.process(event)

        getAllSegmentsFromTable().use { rs ->
            rs.next()

            assertEquals(segmentId.toString(), rs.getString("segment_id"))
            assertEquals("segment name", rs.getString("name"))
            assertEquals("segment description", rs.getString("description"))
            assertEquals(
                listOf(
                    ContractField("fieldA", ContractFieldType.STRING),
                    ContractField("fieldB", ContractFieldType.DECIMAL),
                ),
                Json.decodeFromString(ListSerializer(ContractField.serializer()), rs.getString("grouping_keys")),
            )
            assertEquals("{}", rs.getString("entry_constraint_fields"))
            assertEquals("{}", rs.getString("exit_constraint_fields"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given segment, when ADD_ENTRY_CONSTRAINT_EVENT provided, then add to field entry constraints column`() {
        givenSegment()

        val event = StreamEnclosedEnvelope(
            SEGMENT_STREAM,
            segmentId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                SegmentEvents.ADD_ENTRY_CONSTRAINT_EVENT.name,
                version = 2u,
                SegmentAddEntryConstraintEvent(
                    SegmentConstraint(
                        "contractId",
                        ContractField(name = "fieldA", ContractFieldType.STRING),
                        SegmentConstraintOperator.EQUAL,
                        value = "test"
                    )
                ),
            ),
        )

        worker.process(event)

        getAllSegmentsFromTable().use { rs ->
            rs.next()

            assertEquals(segmentId.toString(), rs.getString("segment_id"))
            assertEquals("segment name", rs.getString("name"))
            assertEquals("segment description", rs.getString("description"))
            assertEquals("[]", rs.getString("grouping_keys"))
            assertEquals(
                mapOf(
                    Pair("contractId.fieldA", SegmentConstraint(
                        "contractId",
                        ContractField(name = "fieldA", ContractFieldType.STRING),
                        SegmentConstraintOperator.EQUAL,
                        value = "test"
                    )),
                ),
                Json.decodeFromString(
                    MapSerializer(String.serializer(), SegmentConstraint.serializer()),
                    rs.getString("entry_constraint_fields")
                ),
            )
            assertEquals("{}", rs.getString("exit_constraint_fields"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given segment with entry constraints, when ADD_ENTRY_CONSTRAINT_EVENT provided, then add to field entry constraints column`() {
        givenSegment(
            entryConstraintFields = Json.encodeToString(
                MapSerializer(String.serializer(), SegmentConstraint.serializer()),
                mapOf(
                    Pair("contractId.fieldA", SegmentConstraint(
                        "contractId",
                        ContractField(name = "fieldA", ContractFieldType.STRING),
                        SegmentConstraintOperator.EQUAL,
                        value = "test"
                    )),
                )
            )
        )

        val event = StreamEnclosedEnvelope(
            SEGMENT_STREAM,
            segmentId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                SegmentEvents.ADD_ENTRY_CONSTRAINT_EVENT.name,
                version = 2u,
                SegmentAddEntryConstraintEvent(
                    SegmentConstraint(
                        "contractId2",
                        ContractField(name = "fieldB", ContractFieldType.STRING),
                        SegmentConstraintOperator.EQUAL,
                        value = "test2"
                    )
                ),
            ),
        )

        worker.process(event)

        getAllSegmentsFromTable().use { rs ->
            rs.next()

            assertEquals(segmentId.toString(), rs.getString("segment_id"))
            assertEquals("segment name", rs.getString("name"))
            assertEquals("segment description", rs.getString("description"))
            assertEquals("[]", rs.getString("grouping_keys"))
            assertEquals(
                mapOf(
                    Pair("contractId.fieldA", SegmentConstraint(
                        "contractId",
                        ContractField(name = "fieldA", ContractFieldType.STRING),
                        SegmentConstraintOperator.EQUAL,
                        value = "test"
                    )),
                    Pair("contractId2.fieldB", SegmentConstraint(
                        "contractId2",
                        ContractField(name = "fieldB", ContractFieldType.STRING),
                        SegmentConstraintOperator.EQUAL,
                        value = "test2"
                    )),
                ),
                Json.decodeFromString(
                    MapSerializer(String.serializer(), SegmentConstraint.serializer()),
                    rs.getString("entry_constraint_fields")
                ),
            )
            assertEquals("{}", rs.getString("exit_constraint_fields"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given segment, when ADD_EXIT_CONSTRAINT_EVENT provided, then add to field exit constraints column`() {
        givenSegment()

        val event = StreamEnclosedEnvelope(
            SEGMENT_STREAM,
            segmentId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                SegmentEvents.ADD_EXIT_CONSTRAINT_EVENT.name,
                version = 2u,
                SegmentAddExitConstraintEvent(
                    SegmentConstraint(
                        "contractId",
                        ContractField(name = "fieldA", ContractFieldType.STRING),
                        SegmentConstraintOperator.EQUAL,
                        value = "test"
                    )
                ),
            ),
        )

        worker.process(event)

        getAllSegmentsFromTable().use { rs ->
            rs.next()

            assertEquals(segmentId.toString(), rs.getString("segment_id"))
            assertEquals("segment name", rs.getString("name"))
            assertEquals("segment description", rs.getString("description"))
            assertEquals("[]", rs.getString("grouping_keys"))
            assertEquals("{}", rs.getString("entry_constraint_fields"))
            assertEquals(
                mapOf(
                    Pair("contractId.fieldA", SegmentConstraint(
                        "contractId",
                        ContractField(name = "fieldA", ContractFieldType.STRING),
                        SegmentConstraintOperator.EQUAL,
                        value = "test"
                    )),
                ),
                Json.decodeFromString(
                    MapSerializer(String.serializer(), SegmentConstraint.serializer()),
                    rs.getString("exit_constraint_fields")
                ),
            )

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given segment with exit constraints, when ADD_EXIT_CONSTRAINT_EVENT provided, then add to field exit constraints column`() {
        givenSegment(
            exitConstraintFields = Json.encodeToString(
                MapSerializer(String.serializer(), SegmentConstraint.serializer()),
                mapOf(
                    Pair("contractId.fieldA", SegmentConstraint(
                        "contractId",
                        ContractField(name = "fieldA", ContractFieldType.STRING),
                        SegmentConstraintOperator.EQUAL,
                        value = "test"
                    )),
                )
            )
        )

        val event = StreamEnclosedEnvelope(
            SEGMENT_STREAM,
            segmentId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                SegmentEvents.ADD_EXIT_CONSTRAINT_EVENT.name,
                version = 2u,
                SegmentAddExitConstraintEvent(
                    SegmentConstraint(
                        "contractId2",
                        ContractField(name = "fieldB", ContractFieldType.STRING),
                        SegmentConstraintOperator.EQUAL,
                        value = "test2"
                    )
                ),
            ),
        )

        worker.process(event)

        getAllSegmentsFromTable().use { rs ->
            rs.next()

            assertEquals(segmentId.toString(), rs.getString("segment_id"))
            assertEquals("segment name", rs.getString("name"))
            assertEquals("segment description", rs.getString("description"))
            assertEquals("[]", rs.getString("grouping_keys"))
            assertEquals("{}", rs.getString("entry_constraint_fields"))
            assertEquals(
                mapOf(
                    Pair("contractId.fieldA", SegmentConstraint(
                        "contractId",
                        ContractField(name = "fieldA", ContractFieldType.STRING),
                        SegmentConstraintOperator.EQUAL,
                        value = "test"
                    )),
                    Pair("contractId2.fieldB", SegmentConstraint(
                        "contractId2",
                        ContractField(name = "fieldB", ContractFieldType.STRING),
                        SegmentConstraintOperator.EQUAL,
                        value = "test2"
                    )),
                ),
                Json.decodeFromString(
                    MapSerializer(String.serializer(), SegmentConstraint.serializer()),
                    rs.getString("exit_constraint_fields")
                ),
            )

            assertFalse(rs.next())
        }
    }

    private fun getAllSegmentsFromTable(): ResultSet {
        return TestDataSource.executeQuery("""
            SELECT segment_id, name, description, grouping_keys, entry_constraint_fields, exit_constraint_fields
            FROM segments.segments_list_rm
        """.trimIndent())
    }

    private fun givenSegment(
        name: String = "segment name",
        description: String = "segment description",
        groupingKeys: String = "[]",
        entryConstraintFields: String = "{}",
        exitConstraintFields: String = "{}",
    ) {
        TestDataSource.executeUpdate("""
            INSERT INTO segments.segments_list_rm (segment_id, name, description, grouping_keys, entry_constraint_fields, exit_constraint_fields)
            VALUES ('$segmentId', '$name', '$description', '$groupingKeys'::jsonb, '$entryConstraintFields'::jsonb, '$exitConstraintFields'::jsonb)
        """.trimIndent())
    }

}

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
            assertEquals("{}", rs.getString("constraint_fields"))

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
            assertEquals("{}", rs.getString("constraint_fields"))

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
            assertEquals("{}", rs.getString("constraint_fields"))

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
            assertEquals("{}", rs.getString("constraint_fields"))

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
            assertEquals("{}", rs.getString("constraint_fields"))

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given segment, when ADD_CONSTRAINT_EVENT provided, then add to field entry constraints column`() {
        givenSegment()

        val event = StreamEnclosedEnvelope(
            SEGMENT_STREAM,
            segmentId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                SegmentEvents.ADD_CONSTRAINT_EVENT.name,
                version = 2u,
                SegmentAddEntryConstraintEvent(
                    SegmentConstraint(
                        "constraintId",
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
                    Pair("constraintId", SegmentConstraint(
                        "constraintId",
                        "contractId",
                        ContractField(name = "fieldA", ContractFieldType.STRING),
                        SegmentConstraintOperator.EQUAL,
                        value = "test"
                    )),
                ),
                Json.decodeFromString(
                    MapSerializer(String.serializer(), SegmentConstraint.serializer()),
                    rs.getString("constraint_fields")
                ),
            )

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given segment with entry constraints, when ADD_CONSTRAINT_EVENT provided, then add to field entry constraints column`() {
        givenSegment(
            constraintFields = Json.encodeToString(
                MapSerializer(String.serializer(), SegmentConstraint.serializer()),
                mapOf(
                    Pair("constraintId", SegmentConstraint(
                        "constraintId",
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
                SegmentEvents.ADD_CONSTRAINT_EVENT.name,
                version = 2u,
                SegmentAddEntryConstraintEvent(
                    SegmentConstraint(
                        "constraintId2",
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
                    Pair("constraintId", SegmentConstraint(
                        "constraintId",
                        "contractId",
                        ContractField(name = "fieldA", ContractFieldType.STRING),
                        SegmentConstraintOperator.EQUAL,
                        value = "test"
                    )),
                    Pair("constraintId2", SegmentConstraint(
                        "constraintId2",
                        "contractId2",
                        ContractField(name = "fieldB", ContractFieldType.STRING),
                        SegmentConstraintOperator.EQUAL,
                        value = "test2"
                    )),
                ),
                Json.decodeFromString(
                    MapSerializer(String.serializer(), SegmentConstraint.serializer()),
                    rs.getString("constraint_fields")
                ),
            )

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given created segment, when SET_CONSTRAINT_RULES_ENGINE_EVENT provided, then add constraint rules field`() {
        givenSegment()

        val event = StreamEnclosedEnvelope(
            SEGMENT_STREAM,
            segmentId.toString(),
            PersistedEventEnvelope(
                InMemoryBookmark(position = 1),
                SegmentEvents.SET_CONSTRAINT_RULES_ENGINE_EVENT.name,
                version = 2u,
                SegmentSetConstraintRulesEngineEvent(listOf(
                    ConstraintRule("constraintId", operation = ConstraintRuleOperation.AND),
                    ConstraintRule(
                        nestedRules = listOf(
                            ConstraintRule("constraintId2", operation = ConstraintRuleOperation.AND),
                            ConstraintRule("constraintId3", operation = ConstraintRuleOperation.AND),
                        ),
                        operation = ConstraintRuleOperation.OR,
                    ),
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
                    ConstraintRule("constraintId", operation = ConstraintRuleOperation.AND),
                    ConstraintRule(
                        nestedRules = listOf(
                            ConstraintRule("constraintId2", operation = ConstraintRuleOperation.AND),
                            ConstraintRule("constraintId3", operation = ConstraintRuleOperation.AND),
                        ),
                        operation = ConstraintRuleOperation.OR,
                    ),
                ), Json.decodeFromString(ListSerializer(ConstraintRule.serializer()), rs.getString("constraint_rules")))

            assertFalse(rs.next())
        }
    }

    private fun getAllSegmentsFromTable(): ResultSet {
        return TestDataSource.executeQuery("""
            SELECT segment_id, name, description, grouping_keys, constraint_fields, constraint_rules
            FROM segments.segments_list_rm
        """.trimIndent())
    }

    private fun givenSegment(
        name: String = "segment name",
        description: String = "segment description",
        groupingKeys: String = "[]",
        constraintFields: String = "{}",
        constraintRules: String = "[]",
    ) {
        TestDataSource.executeUpdate("""
            INSERT INTO segments.segments_list_rm (segment_id, name, description, grouping_keys, constraint_fields, constraint_rules)
            VALUES ('$segmentId', '$name', '$description', '$groupingKeys'::jsonb, '$constraintFields'::jsonb, '$constraintRules'::jsonb)
        """.trimIndent())
    }

}

package com.siliconatom.achilles.segmentprocessor.postgresrepository

import com.siliconatom.achilles.common.FakeTimeService
import com.siliconatom.achilles.common.serialiser.GroupingKeysSerialiser
import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.contract.domain.ContractFieldType
import com.siliconatom.achilles.segment.domain.*
import com.siliconatom.achilles.segmentprocessor.domain.SegmentGroup
import com.siliconatom.achilles.segmentprocessor.domain.SegmentGroupPayloadResult
import com.siliconatom.achilles.segmentprocessor.domain.SegmentGroupStatus
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.*
import javax.sql.DataSource
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PostgresRepositoryTest {

    private lateinit var repository: PostgresRepository

    private val tableName = "${TestDataSource.SEGMENT_PROCESSOR_SCHEMA}.grouping_key_segments"

    private val contractId = UUID.randomUUID().toString()
    private val groupingKeysConstraints = listOf(SegmentGroupingKey(ContractField("fieldGK", ContractFieldType.INTEGER)))
    private val segmentId = UUID.randomUUID()
    private val segment = Segment(
        segmentId,
        "segment name",
        "segment description",
        groupingKeysConstraints,
        constraintFields = setOf(
            SegmentConstraint(
                "constraintId1",
                contractId,
                ContractField("fieldA", ContractFieldType.STRING),
                SegmentConstraintOperator.EQUAL,
                "valueA",
            ),
            SegmentConstraint(
                "constraintId2",
                contractId,
                ContractField("fieldB", ContractFieldType.INTEGER),
                SegmentConstraintOperator.EQUAL,
                "10",
            ),
            SegmentConstraint(
                "constraintId3",
                contractId,
                ContractField("fieldC", ContractFieldType.DECIMAL),
                SegmentConstraintOperator.EQUAL,
                "3.14",
            )
        ),
        constraintRules = listOf(
            ConstraintRule("constraintId1", operation = ConstraintRuleOperation.AND),
            ConstraintRule("constraintId2", operation = ConstraintRuleOperation.AND),
            ConstraintRule("constraintId3", operation = ConstraintRuleOperation.AND),
        ),
    )
    private val groupingKeysUser1 = listOf(10L)
    private val groupingKeysUser2 = listOf(20L, "test_user", 30L)

    private lateinit var dataSource: DataSource

    private val now = Instant.now().truncatedTo(ChronoUnit.MICROS)
    private val timeService = FakeTimeService(now)
    private val utc = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of("UTC")))

    @BeforeEach
    fun setup() {
        dataSource = TestDataSource.prepare()
        repository = PostgresRepository(dataSource, timeService)
    }

    @Test
    fun `given no base segments, when batch loading for grouping keys, then return empty map`() {
        val data = repository.batchLoad(segment, emptySet())

        assertEquals(emptyMap(), data)
    }

    @Test
    fun `given no segment data, when batch loading for grouping keys, then return empty map`() {
        val data = repository.batchLoad(segment, setOf(groupingKeysUser1, groupingKeysUser2))

        assertEquals(emptyMap(), data)
    }

    @Test
    fun `given semi segment data, when batch loading for grouping keys, then return filled in values only`() {
        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload, state)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA", "fieldB": 5}'::jsonb, '{}'::jsonb),
                ('${segment.id}', '[20,"test_user",30]', '{}'::jsonb, '{"fieldT": "valueT", "fieldS": 5}'::jsonb, '{}'::jsonb)
        """.trimIndent())

        val actualData = repository.batchLoad(segment, setOf(groupingKeysUser1, groupingKeysUser2))
        val expectedData = mapOf(
            groupingKeysUser1 to SegmentGroupPayloadResult(
                eventPayload = mapOf(
                    Pair("fieldA", "valueA"),
                    Pair("fieldB", 5L),
                ),
                statePayload = emptyMap(),
                currentStatus = SegmentGroupStatus.PENDING,
            ),
            groupingKeysUser2 to SegmentGroupPayloadResult(
                eventPayload = mapOf(
                    Pair("fieldT", "valueT"),
                    Pair("fieldS", 5L),
                ),
                statePayload = emptyMap(),
                currentStatus = SegmentGroupStatus.PENDING,
            ),
        )
        assertEquals(expectedData, actualData)
    }

    @Test
    fun `given segment data with entered timestamp, when batch loading for grouping key, then return group with entered status`() {
        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload, state, entered_at)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA", "fieldB": 5}'::jsonb, '{}'::jsonb, '$now')
        """.trimIndent())

        val actualData = repository.batchLoad(segment, setOf(groupingKeysUser1))
        val expectedData = mapOf<List<Any>, SegmentGroupPayloadResult>(
            groupingKeysUser1 to SegmentGroupPayloadResult(
                eventPayload = mapOf(
                    Pair("fieldA", "valueA"),
                    Pair("fieldB", 5L),
                ),
                statePayload = emptyMap(),
                currentStatus = SegmentGroupStatus.ENTERED,
            ),
        )
        assertEquals(expectedData, actualData)
    }

    @Test
    fun `given segment data with exited timestamp, when batch loading for grouping key, then return group with exited status`() {
        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload, state, entered_at, exited_at)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA", "fieldB": 5}'::jsonb, '{}'::jsonb, '$now', '${now.plusSeconds(10)}')
        """.trimIndent())

        val actualData = repository.batchLoad(segment, setOf(groupingKeysUser1))
        val expectedData = mapOf<List<Any>, SegmentGroupPayloadResult>(
            groupingKeysUser1 to SegmentGroupPayloadResult(
                eventPayload = mapOf(
                    Pair("fieldA", "valueA"),
                    Pair("fieldB", 5L),
                ),
                statePayload = emptyMap(),
                currentStatus = SegmentGroupStatus.EXITED,
            ),
        )
        assertEquals(expectedData, actualData)
    }

    @Test
    fun `given no segment data, when event batch progresses, then save the new fields in repository`() {
        val newFields = mapOf(
            SegmentGroup(segment, groupingKeysUser1) to mapOf(Pair("fieldA", "valueA")),
            SegmentGroup(segment, groupingKeysUser2) to mapOf(Pair("fieldT", "valueT"))
        )

        repository.progress(newFields, stateUpdates = emptyMap())

        val expectedData = listOf(
            SegmentGroupingKeyData(
                segmentId = segment.id,
                groupingKeys = groupingKeysUser1,
                payload = mapOf<String, Any>(Pair("fieldA", "valueA")),
            ),
            SegmentGroupingKeyData(
                segmentId = segment.id,
                groupingKeys = groupingKeysUser2,
                payload = mapOf<String, Any>(Pair("fieldT", "valueT")),
            ),
        )

        assertEquals(expectedData, loadAllData())
    }

    @Test
    fun `given segment data, when event batch progresses with new fields only, then new fields are saved in repository`() {
        val anotherSegmentId = UUID.randomUUID()
        val anotherSegment = segment.copy(id = anotherSegmentId) // the other fields are not used so does not really matter

        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload, state)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA"}'::jsonb, '{}'::jsonb),
                ('${anotherSegment.id}', '[20,"test_user",30]', '{}'::jsonb, '{"fieldT": "valueT"}'::jsonb, '{}'::jsonb)
        """.trimIndent())

        val newFields = mapOf(
            SegmentGroup(segment, groupingKeysUser1) to mapOf(Pair("fieldB", 10L)),
            SegmentGroup(anotherSegment, groupingKeysUser2) to mapOf(Pair("fieldS", 50L))
        )

        repository.progress(newFields, stateUpdates = emptyMap())

        val expectedData = listOf(
            SegmentGroupingKeyData(
                segmentId = segment.id,
                groupingKeys = groupingKeysUser1,
                payload = mapOf<String, Any>(
                    Pair("fieldA", "valueA"),
                    Pair("fieldB", 10L),
                ),
            ),
            SegmentGroupingKeyData(
                segmentId = anotherSegmentId,
                groupingKeys = groupingKeysUser2,
                payload = mapOf<String, Any>(
                    Pair("fieldT", "valueT"),
                    Pair("fieldS", 50L),
                ),
            ),
        )

        assertEquals(expectedData, loadAllData())
    }

    @Test
    fun `given segment data, when event batch progresses with new fields and new existing field, then only new fields are saved in repository`() {
        val anotherSegmentId = UUID.randomUUID()
        val anotherSegment = segment.copy(id = anotherSegmentId) // the other fields are not used so does not really matter

        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload, state)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA"}'::jsonb, '{}'::jsonb),
                ('${anotherSegment.id}', '[20,"test_user",30]', '{}'::jsonb, '{"fieldT": "valueT"}'::jsonb, '{}'::jsonb)
        """.trimIndent())

        val newFields = mapOf(
            SegmentGroup(segment, groupingKeysUser1) to mapOf(
                Pair("fieldA", "NEW_VALUE"),
                Pair("fieldB", 10L),
            ),
            SegmentGroup(anotherSegment, groupingKeysUser2) to mapOf(
                Pair("fieldT", "SHOULD_NOT_USE_THIS"),
                Pair("fieldS", 50L),
            )
        )

        repository.progress(newFields, stateUpdates = emptyMap())

        val expectedData = listOf(
            SegmentGroupingKeyData(
                segmentId = segment.id,
                groupingKeys = groupingKeysUser1,
                payload = mapOf<String, Any>(
                    Pair("fieldA", "valueA"),
                    Pair("fieldB", 10L),
                ),
            ),
            SegmentGroupingKeyData(
                segmentId = anotherSegmentId,
                groupingKeys = groupingKeysUser2,
                payload = mapOf<String, Any>(
                    Pair("fieldT", "valueT"),
                    Pair("fieldS", 50L),
                ),
            ),
        )

        assertEquals(expectedData, loadAllData())
    }

    @Test
    fun `given no segment data, when event batch saves, then save the new fields in repository and update complete flag`() {
        val nextMaxCurrentID = TestDataSource.getCurrentMaxTxId() + 1

        val anotherSegmentId = UUID.randomUUID()
        val anotherSegment = segment.copy(id = anotherSegmentId) // the other fields are not used so does not really matter

        repository.saveEntry(mapOf(
            SegmentGroup(segment, groupingKeysUser1) to mapOf(
                Pair("fieldA", "valueA"),
                Pair("fieldB", 10L),
                Pair("fieldC", 3.14),
            ),
            SegmentGroup(anotherSegment, groupingKeysUser2) to mapOf(
                Pair("fieldD", "valueD"),
                Pair("fieldE", 20L),
                Pair("fieldF", 6.14),
            ),
        ))

        val expectedData = listOf(
            SegmentGroupingKeyData(
                txId = nextMaxCurrentID,
                index = 1,
                enteredAt = now,
                segmentId = segment.id,
                groupingKeys = groupingKeysUser1,
                payload = mapOf<String, Any>(
                    Pair("fieldA", "valueA"),
                    Pair("fieldB", 10L),
                    Pair("fieldC", 3.14),
                ),
            ),
            SegmentGroupingKeyData(
                txId = nextMaxCurrentID,
                index = 2,
                enteredAt = now,
                segmentId = anotherSegmentId,
                groupingKeys = groupingKeysUser2,
                payload = mapOf<String, Any>(
                    Pair("fieldD", "valueD"),
                    Pair("fieldE", 20L),
                    Pair("fieldF", 6.14),
                ),
            ),
        )

        assertEquals(expectedData, loadAllData())
    }

    @Test
    fun `given segment data, when event batch saves with new fields, then new fields are saved in repository and complete flag is set to true`() {
        val anotherSegmentId = UUID.randomUUID()
        val anotherSegment = segment.copy(id = anotherSegmentId) // the other fields are not used so does not really matter

        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload, state)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA"}'::jsonb, '{}'::jsonb),
                ('${anotherSegment.id}', '[20,"test_user",30]', '{}'::jsonb, '{"fieldD": "valueD"}'::jsonb, '{}'::jsonb)
        """.trimIndent())

        val nextMaxCurrentID = TestDataSource.getCurrentMaxTxId() + 1

        repository.saveEntry(mapOf(
            SegmentGroup(segment, groupingKeysUser1) to mapOf(
                Pair("fieldA", "value_SHOULD_NOT_USE"),
                Pair("fieldB", 10L),
                Pair("fieldC", 3.14),
            ),
            SegmentGroup(anotherSegment, groupingKeysUser2) to mapOf(
                Pair("fieldD", "value_SHOULD_NOT_USE"),
                Pair("fieldE", 20L),
                Pair("fieldF", 6.14),
            ),
        ))

        val expectedData = listOf(
            SegmentGroupingKeyData(
                txId = nextMaxCurrentID,
                index = 1,
                enteredAt = now,
                segmentId = segment.id,
                groupingKeys = groupingKeysUser1,
                payload = mapOf<String, Any>(
                    Pair("fieldA", "valueA"),
                    Pair("fieldB", 10L),
                    Pair("fieldC", 3.14),
                ),
            ),
            SegmentGroupingKeyData(
                txId = nextMaxCurrentID,
                index = 2,
                enteredAt = now,
                segmentId = anotherSegmentId,
                groupingKeys = groupingKeysUser2,
                payload = mapOf<String, Any>(
                    Pair("fieldD", "valueD"),
                    Pair("fieldE", 20L),
                    Pair("fieldF", 6.14),
                ),
            ),
        )

        assertEquals(expectedData, loadAllData())
    }

    @Test
    fun `given segment data, when event batch saves exit, then new fields are saved in repository and exited at flag is set to true`() {
        val anotherSegmentId = UUID.randomUUID()
        val anotherSegment = segment.copy(id = anotherSegmentId) // the other fields are not used so does not really matter

        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload, state)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA"}'::jsonb, '{}'::jsonb),
                ('${anotherSegment.id}', '[20,"test_user",30]', '{}'::jsonb, '{"fieldD": "valueD"}'::jsonb, '{}'::jsonb)
        """.trimIndent())

        val nextMaxCurrentID = TestDataSource.getCurrentMaxTxId() + 1

        repository.saveExit(mapOf(
            SegmentGroup(segment, groupingKeysUser1) to mapOf(
                Pair("fieldA", "value_SHOULD_NOT_USE"),
                Pair("fieldB", 10L),
                Pair("fieldC", 3.14),
            ),
            SegmentGroup(anotherSegment, groupingKeysUser2) to mapOf(
                Pair("fieldD", "value_SHOULD_NOT_USE"),
                Pair("fieldE", 20L),
                Pair("fieldF", 6.14),
            ),
        ))

        val expectedData = listOf(
            SegmentGroupingKeyData(
                txId = nextMaxCurrentID,
                index = 1,
                exitedAt = now,
                segmentId = segment.id,
                groupingKeys = groupingKeysUser1,
                payload = mapOf<String, Any>(
                    Pair("fieldA", "valueA"),
                    Pair("fieldB", 10L),
                    Pair("fieldC", 3.14),
                ),
            ),
            SegmentGroupingKeyData(
                txId = nextMaxCurrentID,
                index = 2,
                exitedAt = now,
                segmentId = anotherSegmentId,
                groupingKeys = groupingKeysUser2,
                payload = mapOf<String, Any>(
                    Pair("fieldD", "valueD"),
                    Pair("fieldE", 20L),
                    Pair("fieldF", 6.14),
                ),
            ),
        )

        assertEquals(expectedData, loadAllData())
    }

    @Test
    fun `given no segment data, when progressing with state data, then save both progressed field and state field`() {
        val newFields = mapOf(
            SegmentGroup(segment, groupingKeysUser1) to mapOf(Pair("fieldA", "valueA")),
            SegmentGroup(segment, groupingKeysUser2) to mapOf(Pair("fieldT", "valueT"))
        )

        val stateUpdateFields = mapOf(
            SegmentGroup(segment, groupingKeysUser1) to mapOf(Pair("fieldB", 50L)),
        )

        repository.progress(newFields, stateUpdateFields)

        val expectedData = listOf(
            SegmentGroupingKeyData(
                segmentId = segment.id,
                groupingKeys = groupingKeysUser1,
                payload = mapOf<String, Any>(Pair("fieldA", "valueA")),
                state = mapOf<String, Any>(Pair("fieldB", 50L)),
            ),
            SegmentGroupingKeyData(
                segmentId = segment.id,
                groupingKeys = groupingKeysUser2,
                payload = mapOf<String, Any>(Pair("fieldT", "valueT")),
                state = emptyMap(),
            ),
        )

        assertEquals(expectedData, loadAllData())
    }

    @Test
    fun `given segment data, when progressing with state data, then save both progressed field and updated state field`() {
        val anotherSegmentId = UUID.randomUUID()
        val anotherSegment = segment.copy(id = anotherSegmentId) // the other fields are not used so does not really matter

        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload, state)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA"}'::jsonb, '{"fieldB": 25}'::jsonb),
                ('${anotherSegment.id}', '[20,"test_user",30]', '{}'::jsonb, '{"fieldT": "valueT"}'::jsonb, '{"fieldC": 25}'::jsonb)
        """.trimIndent())

        val newFields = mapOf(
            SegmentGroup(segment, groupingKeysUser1) to mapOf(
                Pair("fieldA", "NEW_VALUE"),
                Pair("fieldB", 10L),
            ),
            SegmentGroup(anotherSegment, groupingKeysUser2) to mapOf(
                Pair("fieldT", "SHOULD_NOT_USE_THIS"),
                Pair("fieldS", 50L),
            )
        )

        val stateUpdateFields = mapOf(
            SegmentGroup(segment, groupingKeysUser1) to mapOf(Pair("fieldB", 50L)),
        )

        repository.progress(newFields, stateUpdateFields)

        val expectedData = listOf(
            SegmentGroupingKeyData(
                segmentId = segment.id,
                groupingKeys = groupingKeysUser1,
                payload = mapOf<String, Any>(
                    Pair("fieldA", "valueA"),
                    Pair("fieldB", 10L),
                ),
                state = mapOf<String, Any>(Pair("fieldB", 50L)),
            ),
            SegmentGroupingKeyData(
                segmentId = anotherSegmentId,
                groupingKeys = groupingKeysUser2,
                payload = mapOf<String, Any>(
                    Pair("fieldT", "valueT"),
                    Pair("fieldS", 50L),
                ),
                state = mapOf<String, Any>(Pair("fieldC", 25L)),
            ),
        )

        assertEquals(expectedData, loadAllData())
    }

    @Test
    fun `given segment data, when progressing with partial state data, then save both progressed field and updated state field`() {
        val anotherSegmentId = UUID.randomUUID()
        val anotherSegment = segment.copy(id = anotherSegmentId) // the other fields are not used so does not really matter

        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload, state)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA"}'::jsonb, '{"fieldD": 25}'::jsonb),
                ('${anotherSegment.id}', '[20,"test_user",30]', '{}'::jsonb, '{"fieldT": "valueT"}'::jsonb, '{"fieldC": 25}'::jsonb)
        """.trimIndent())

        val newFields = mapOf(
            SegmentGroup(segment, groupingKeysUser1) to mapOf(
                Pair("fieldA", "NEW_VALUE"),
                Pair("fieldB", 10L),
            ),
            SegmentGroup(anotherSegment, groupingKeysUser2) to mapOf(
                Pair("fieldT", "SHOULD_NOT_USE_THIS"),
                Pair("fieldS", 50L),
            )
        )

        val stateUpdateFields = mapOf(
            SegmentGroup(segment, groupingKeysUser1) to mapOf(Pair("fieldB", 50L)),
        )

        repository.progress(newFields, stateUpdateFields)

        val expectedData = listOf(
            SegmentGroupingKeyData(
                segmentId = segment.id,
                groupingKeys = groupingKeysUser1,
                payload = mapOf<String, Any>(
                    Pair("fieldA", "valueA"),
                    Pair("fieldB", 10L),
                ),
                state = mapOf<String, Any>(
                    Pair("fieldD", 25L),
                    Pair("fieldB", 50L),
                ),
            ),
            SegmentGroupingKeyData(
                segmentId = anotherSegmentId,
                groupingKeys = groupingKeysUser2,
                payload = mapOf<String, Any>(
                    Pair("fieldT", "valueT"),
                    Pair("fieldS", 50L),
                ),
                state = mapOf<String, Any>(Pair("fieldC", 25L)),
            ),
        )

        assertEquals(expectedData, loadAllData())
    }

    @Test
    fun `given segment data, when progressing with state data only, then only update state field`() {
        val anotherSegmentId = UUID.randomUUID()
        val anotherSegment = segment.copy(id = anotherSegmentId) // the other fields are not used so does not really matter

        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload, state)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA"}'::jsonb, '{"fieldD": 25}'::jsonb),
                ('${anotherSegment.id}', '[20,"test_user",30]', '{}'::jsonb, '{"fieldT": "valueT"}'::jsonb, '{"fieldC": 25}'::jsonb)
        """.trimIndent())

        val stateUpdateFields = mapOf(
            SegmentGroup(segment, groupingKeysUser1) to mapOf(Pair("fieldD", 50L)),
        )

        repository.progress(newFields = emptyMap(), stateUpdateFields)

        val expectedData = listOf(
            SegmentGroupingKeyData(
                segmentId = segment.id,
                groupingKeys = groupingKeysUser1,
                payload = mapOf<String, Any>(Pair("fieldA", "valueA")),
                state = mapOf<String, Any>(Pair("fieldD", 50L)),
            ),
            SegmentGroupingKeyData(
                segmentId = anotherSegmentId,
                groupingKeys = groupingKeysUser2,
                payload = mapOf<String, Any>(Pair("fieldT", "valueT")),
                state = mapOf<String, Any>(Pair("fieldC", 25L)),
            ),
        )

        assertEquals(expectedData, loadAllData())
    }

    @Test
    fun `given no segment data, when reset for segment, then nothing happens`() {
        repository.reset(segment)

        assertTrue(loadAllData().isEmpty())
    }

    @Test
    fun `given segment data, when reset for segment, then delete the data`() {
        writeData(
            SegmentGroupingKeyData(
                segmentId = segment.id,
                groupingKeys = groupingKeysUser1,
                payload = mapOf<String, Any>(Pair("fieldA", "valueA")),
                state = mapOf<String, Any>(Pair("fieldD", 50L)),
            ),
        )

        repository.reset(segment)

        assertTrue(loadAllData().isEmpty())
    }

    @Test
    fun `given multiple segment data for same segment, when reset for segment, then delete all data`() {
        writeData(
            SegmentGroupingKeyData(
                segmentId = segment.id,
                groupingKeys = groupingKeysUser1,
                payload = mapOf<String, Any>(Pair("fieldA", "valueA")),
                state = mapOf<String, Any>(Pair("fieldD", 50L)),
            ),
        )

        writeData(
            SegmentGroupingKeyData(
                segmentId = segment.id,
                groupingKeys = groupingKeysUser2,
                payload = mapOf<String, Any>(Pair("fieldB", "valueB")),
                state = mapOf<String, Any>(Pair("fieldC", 1L)),
            ),
        )

        repository.reset(segment)

        assertTrue(loadAllData().isEmpty())
    }

    @Test
    fun `given segment data for different segment, when reset for segment, then do nothing`() {
        val anotherSegmentId = UUID.randomUUID()

        writeData(
            SegmentGroupingKeyData(
                segmentId = segment.id,
                groupingKeys = groupingKeysUser1,
                payload = mapOf<String, Any>(Pair("fieldA", "valueA")),
                state = mapOf<String, Any>(Pair("fieldD", 50L)),
            ),
        )

        writeData(
            SegmentGroupingKeyData(
                segmentId = anotherSegmentId,
                groupingKeys = groupingKeysUser2,
                payload = mapOf<String, Any>(Pair("fieldB", "valueB")),
                state = mapOf<String, Any>(Pair("fieldC", 1L)),
            ),
        )

        repository.reset(segment)

        val expectedData = listOf(
            SegmentGroupingKeyData(
                segmentId = anotherSegmentId,
                groupingKeys = groupingKeysUser2,
                payload = mapOf<String, Any>(Pair("fieldB", "valueB")),
                state = mapOf<String, Any>(Pair("fieldC", 1L)),
            )
        )

        assertEquals(expectedData, loadAllData())
    }

    private fun loadAllData(): List<SegmentGroupingKeyData> {
        val dataSet = mutableListOf<SegmentGroupingKeyData>()

        TestDataSource.executeQuery("""
            SELECT cdc_tx_id, cdc_index, segment_id, grouping_keys, entered_at, exited_at, metadata, payload, state
            FROM $tableName
            ORDER BY cdc_tx_id, cdc_index, grouping_keys
        """.trimIndent()).use { rs ->
            while (rs.next()) {
                var txId: Long? = rs.getLong("cdc_tx_id")
                if (rs.wasNull()) {
                    txId = null
                }

                var index: Long? = rs.getLong("cdc_index")
                if (rs.wasNull()) {
                    index = null
                }

                var enteredAt: Instant? = rs.getTimestamp("entered_at", utc)?.toInstant()
                var exitedAt: Instant? = rs.getTimestamp("exited_at", utc)?.toInstant()

                dataSet.add(
                    SegmentGroupingKeyData(
                        txId,
                        index,
                        UUID.fromString(rs.getString("segment_id")),
                        GroupingKeysSerialiser.decode(Json.parseToJsonElement(rs.getString("grouping_keys"))),
                        enteredAt,
                        exitedAt,
                        metadata = emptyMap(),
                        PayloadSerialiser.decode(Json.parseToJsonElement(rs.getString("payload"))),
                        PayloadSerialiser.decode(Json.parseToJsonElement(rs.getString("state"))),
                    )
                )
            }
        }

        return dataSet
    }

    private fun writeData(data: SegmentGroupingKeyData) {
        val groupingKeyEncoded = GroupingKeysSerialiser.encode(data.groupingKeys)
        val payloadEncoded = PayloadSerialiser.encode(data.payload)
        val stateEncoded = PayloadSerialiser.encode(data.state)

        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (cdc_tx_id, cdc_index, segment_id, grouping_keys, entered_at, exited_at, metadata, payload, state)
            VALUES (${data.txId ?: "null"}, ${data.index ?: "null"}, '${data.segmentId}', '$groupingKeyEncoded', ${data.enteredAt ?: "null"}, ${data.exitedAt ?: "null"}, '{}'::jsonb, '$payloadEncoded'::jsonb, '$stateEncoded'::jsonb)
        """.trimIndent())
    }

    private data class SegmentGroupingKeyData(
        val txId: Long? = null,
        val index: Long? = null,
        val segmentId: UUID,
        val groupingKeys: List<Any>,
        val enteredAt: Instant? = null,
        val exitedAt: Instant? = null,
        val metadata: Map<String, Any> = emptyMap(),
        val payload: Map<String, Any> = emptyMap(),
        val state: Map<String, Any> = emptyMap(),
    )

}

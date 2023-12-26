package com.siliconatom.achilles.segmentprocessor.postgresrepository

import com.siliconatom.achilles.common.FakeTimeService
import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.contract.domain.ContractFieldType
import com.siliconatom.achilles.segment.domain.*
import com.siliconatom.achilles.segmentprocessor.domain.SegmentGroup
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneId
import java.util.*
import javax.sql.DataSource
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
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
        setOf(
            SegmentConstraint(
                contractId,
                ContractField("fieldA", ContractFieldType.STRING),
                SegmentConstraintOperator.EQUAL,
                "valueA",
            ),
            SegmentConstraint(
                contractId,
                ContractField("fieldB", ContractFieldType.INTEGER),
                SegmentConstraintOperator.EQUAL,
                "10",
            ),
            SegmentConstraint(
                contractId,
                ContractField("fieldC", ContractFieldType.DECIMAL),
                SegmentConstraintOperator.EQUAL,
                "3.14",
            )
        )
    )
    private val groupingKeysUser1 = listOf(10L)
    private val groupingKeysUser2 = listOf(20L, "test_user", 30L)

    private lateinit var dataSource: DataSource

    private val now = Instant.now()
    private val timeService = FakeTimeService(now)
    private val utc = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of("UTC")))

    @BeforeEach
    fun setup() {
        dataSource = TestDataSource.prepare()
        repository = PostgresRepository(dataSource, timeService)
    }

    @Test
    fun `given no segment data, when loading for grouping key, then return empty map`() {
        val data = repository.load(segment, groupingKeysUser1)

        assertEquals(emptyMap(), data)
    }

    @Test
    fun `given semi segment data, when loading for grouping key, then return filled in values only`() {
        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA", "fieldB": 5}'::jsonb)
        """.trimIndent())

        val actualData = repository.load(segment, groupingKeysUser1)
        val expectedData = mapOf(
            Pair("fieldA", "valueA"),
            Pair("fieldB", 5L),
        )
        assertEquals(expectedData, actualData)
    }

    @Test
    fun `given completed segment data, when loading for grouping key, then return full values`() {
        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA", "fieldB": 5, "fieldC": 3.14}'::jsonb)
        """.trimIndent())

        val actualData = repository.load(segment, groupingKeysUser1)
        val expectedData = mapOf(
            Pair("fieldA", "valueA"),
            Pair("fieldB", 5L),
            Pair("fieldC", 3.14),
        )
        assertEquals(expectedData, actualData)
    }

    @Test
    fun `given no segment data, when event progresses, then save the new fields in repository`() {
        repository.progress(segment, groupingKeysUser1, mapOf(Pair("fieldA", "valueA")))

        TestDataSource.executeQuery("""
            SELECT segment_id, grouping_keys, entered_at, entered_at_tx_id, metadata, payload
            FROM $tableName
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(segment.id.toString(), rs.getString("segment_id"))
            assertEquals("[10]", rs.getString("grouping_keys"))
            assertNull(rs.getString("entered_at"))
            assertEquals(0L, rs.getLong("entered_at_tx_id")) // this will be 0 since jdbc will convert the null to 0
            assertTrue(rs.wasNull())
            assertEquals(
                mapOf<String, Any>(Pair("fieldA", "valueA")),
                PayloadSerialiser.decode(Json.parseToJsonElement(rs.getString("payload")))
            )

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given segment data, when event progresses with new fields only, then new fields are saved in repository`() {
        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA"}'::jsonb)
        """.trimIndent())

        repository.progress(segment, groupingKeysUser1, mapOf(Pair("fieldB", 10L)))

        TestDataSource.executeQuery("""
            SELECT segment_id, grouping_keys, entered_at, entered_at_tx_id, metadata, payload
            FROM $tableName
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(segment.id.toString(), rs.getString("segment_id"))
            assertEquals("[10]", rs.getString("grouping_keys"))
            assertNull(rs.getString("entered_at"))
            assertEquals(0L, rs.getLong("entered_at_tx_id")) // this will be 0 since jdbc will convert the null to 0
            assertTrue(rs.wasNull())
            assertEquals(
                mapOf<String, Any>(
                    Pair("fieldA", "valueA"),
                    Pair("fieldB", 10L),
                ),
                PayloadSerialiser.decode(Json.parseToJsonElement(rs.getString("payload")))
            )

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given segment data, when event progresses with new fields and new existing field, then only new fields are saved in repository`() {
        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA"}'::jsonb)
        """.trimIndent())

        repository.progress(segment, groupingKeysUser1, mapOf(
            Pair("fieldA", "NEW_VALUE"),
            Pair("fieldB", 10L),
        ))

        TestDataSource.executeQuery("""
            SELECT segment_id, grouping_keys, entered_at, entered_at_tx_id, metadata, payload
            FROM $tableName
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(segment.id.toString(), rs.getString("segment_id"))
            assertEquals("[10]", rs.getString("grouping_keys"))
            assertNull(rs.getString("entered_at"))
            assertEquals(0L, rs.getLong("entered_at_tx_id")) // this will be 0 since jdbc will convert the null to 0
            assertTrue(rs.wasNull())
            assertEquals(
                mapOf<String, Any>(
                    Pair("fieldA", "valueA"),
                    Pair("fieldB", 10L),
                ),
                PayloadSerialiser.decode(Json.parseToJsonElement(rs.getString("payload")))
            )

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given no segment data, when event saves, then save the new fields in repository and update complete flag`() {
        val nextMaxCurrentID = TestDataSource.getCurrentMaxTxId() + 1

        repository.save(segment, groupingKeysUser1, mapOf(
            Pair("fieldA", "valueA"),
            Pair("fieldB", 10L),
            Pair("fieldC", 3.14),
        ))

        TestDataSource.executeQuery("""
            SELECT segment_id, grouping_keys, entered_at, entered_at_tx_id, metadata, payload
            FROM $tableName
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(segment.id.toString(), rs.getString("segment_id"))
            assertEquals("[10]", rs.getString("grouping_keys"))
            assertEquals(now, rs.getTimestamp("entered_at", utc).toInstant())
            assertEquals(nextMaxCurrentID, rs.getLong("entered_at_tx_id"))
            assertEquals(
                mapOf<String, Any>(
                    Pair("fieldA", "valueA"),
                    Pair("fieldB", 10L),
                    Pair("fieldC", 3.14),
                ),
                PayloadSerialiser.decode(Json.parseToJsonElement(rs.getString("payload")))
            )

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given segment data, when event saves with new fields, then new fields are saved in repository and complete flag is set to true`() {
        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA"}'::jsonb)
        """.trimIndent())

        repository.save(segment, groupingKeysUser1, mapOf(
            Pair("fieldA", "value_SHOULD_NOT_USE"),
            Pair("fieldB", 10L),
            Pair("fieldC", 3.14),
        ))

        TestDataSource.executeQuery("""
            SELECT segment_id, grouping_keys, entered_at, metadata, payload
            FROM $tableName
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(segment.id.toString(), rs.getString("segment_id"))
            assertEquals("[10]", rs.getString("grouping_keys"))
            assertEquals(now, rs.getTimestamp("entered_at", utc).toInstant())
            assertEquals(
                mapOf<String, Any>(
                    Pair("fieldA", "valueA"),
                    Pair("fieldB", 10L),
                    Pair("fieldC", 3.14),
                ),
                PayloadSerialiser.decode(Json.parseToJsonElement(rs.getString("payload")))
            )

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given no segment data, when batch loading for grouping keys, then return empty map`() {
        val segmentGroups = listOf(
            SegmentGroup(segment, groupingKeysUser1),
            SegmentGroup(segment, groupingKeysUser2),
        )
        val data = repository.batchLoad(segmentGroups)

        assertEquals(mapOf(
            SegmentGroup(segment, groupingKeysUser1) to emptyMap(),
            SegmentGroup(segment, groupingKeysUser2) to emptyMap(),
        ), data)
    }

    @Test
    fun `given semi segment data, when batch loading for grouping keys, then return filled in values only`() {
        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA", "fieldB": 5}'::jsonb),
                ('${segment.id}', '[20,"test_user",30]', '{}'::jsonb, '{"fieldT": "valueT", "fieldS": 5}'::jsonb)
        """.trimIndent())

        val segmentGroups = listOf(
            SegmentGroup(segment, groupingKeysUser1),
            SegmentGroup(segment, groupingKeysUser2),
        )

        val actualData = repository.batchLoad(segmentGroups)
        val expectedData = mapOf(
            SegmentGroup(segment, groupingKeysUser1) to mapOf(
                Pair("fieldA", "valueA"),
                Pair("fieldB", 5L),
            ),
            SegmentGroup(segment, groupingKeysUser2) to mapOf(
                Pair("fieldT", "valueT"),
                Pair("fieldS", 5L),
            ),
        )
        assertEquals(expectedData, actualData)
    }

    @Test
    fun `given different segment data, when batch loading for grouping key, then return both values`() {
        val anotherSegmentId = UUID.randomUUID()
        val anotherSegment = segment.copy(id = anotherSegmentId) // the other fields are not used so does not really matter

        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA", "fieldB": 5}'::jsonb),
                ('${anotherSegment.id}', '[20,"test_user",30]', '{}'::jsonb, '{"fieldT": "valueT", "fieldS": 5}'::jsonb)
        """.trimIndent())

        val segmentGroups = listOf(
            SegmentGroup(segment, groupingKeysUser1),
            SegmentGroup(anotherSegment, groupingKeysUser2),
        )

        val actualData = repository.batchLoad(segmentGroups)
        val expectedData = mapOf(
            SegmentGroup(segment, groupingKeysUser1) to mapOf(
                Pair("fieldA", "valueA"),
                Pair("fieldB", 5L),
            ),
            SegmentGroup(anotherSegment, groupingKeysUser2) to mapOf(
                Pair("fieldT", "valueT"),
                Pair("fieldS", 5L),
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

        repository.progress(newFields)

        TestDataSource.executeQuery("""
            SELECT segment_id, grouping_keys, entered_at, entered_at_tx_id, metadata, payload
            FROM $tableName
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(segment.id.toString(), rs.getString("segment_id"))
            assertEquals("[10]", rs.getString("grouping_keys"))
            assertNull(rs.getString("entered_at"))
            assertEquals(0L, rs.getLong("entered_at_tx_id")) // this will be 0 since jdbc will convert the null to 0
            assertTrue(rs.wasNull())
            assertEquals(
                mapOf<String, Any>(Pair("fieldA", "valueA")),
                PayloadSerialiser.decode(Json.parseToJsonElement(rs.getString("payload")))
            )

            rs.next()

            assertEquals(segment.id.toString(), rs.getString("segment_id"))
            assertEquals("""[20,"test_user",30]""", rs.getString("grouping_keys"))
            assertNull(rs.getString("entered_at"))
            assertEquals(0L, rs.getLong("entered_at_tx_id")) // this will be 0 since jdbc will convert the null to 0
            assertTrue(rs.wasNull())
            assertEquals(
                mapOf<String, Any>(Pair("fieldT", "valueT")),
                PayloadSerialiser.decode(Json.parseToJsonElement(rs.getString("payload")))
            )

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given segment data, when event batch progresses with new fields only, then new fields are saved in repository`() {
        val anotherSegmentId = UUID.randomUUID()
        val anotherSegment = segment.copy(id = anotherSegmentId) // the other fields are not used so does not really matter

        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA"}'::jsonb),
                ('${anotherSegment.id}', '[20,"test_user",30]', '{}'::jsonb, '{"fieldT": "valueT"}'::jsonb)
        """.trimIndent())

        val newFields = mapOf(
            SegmentGroup(segment, groupingKeysUser1) to mapOf(Pair("fieldB", 10L)),
            SegmentGroup(anotherSegment, groupingKeysUser2) to mapOf(Pair("fieldS", 50L))
        )

        repository.progress(newFields)

        TestDataSource.executeQuery("""
            SELECT segment_id, grouping_keys, entered_at, entered_at_tx_id, metadata, payload
            FROM $tableName
            ORDER BY grouping_keys
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(segment.id.toString(), rs.getString("segment_id"))
            assertEquals("[10]", rs.getString("grouping_keys"))
            assertNull(rs.getString("entered_at"))
            assertEquals(0L, rs.getLong("entered_at_tx_id")) // this will be 0 since jdbc will convert the null to 0
            assertTrue(rs.wasNull())
            assertEquals(
                mapOf<String, Any>(
                    Pair("fieldA", "valueA"),
                    Pair("fieldB", 10L),
                ),
                PayloadSerialiser.decode(Json.parseToJsonElement(rs.getString("payload")))
            )

            rs.next()

            assertEquals(anotherSegment.id.toString(), rs.getString("segment_id"))
            assertEquals("""[20,"test_user",30]""", rs.getString("grouping_keys"))
            assertNull(rs.getString("entered_at"))
            assertEquals(0L, rs.getLong("entered_at_tx_id")) // this will be 0 since jdbc will convert the null to 0
            assertTrue(rs.wasNull())
            assertEquals(
                mapOf<String, Any>(
                    Pair("fieldT", "valueT"),
                    Pair("fieldS", 50L),
                ),
                PayloadSerialiser.decode(Json.parseToJsonElement(rs.getString("payload")))
            )

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given segment data, when event batch progresses with new fields and new existing field, then only new fields are saved in repository`() {
        val anotherSegmentId = UUID.randomUUID()
        val anotherSegment = segment.copy(id = anotherSegmentId) // the other fields are not used so does not really matter

        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA"}'::jsonb),
                ('${anotherSegment.id}', '[20,"test_user",30]', '{}'::jsonb, '{"fieldT": "valueT"}'::jsonb)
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

        repository.progress(newFields)

        TestDataSource.executeQuery("""
            SELECT segment_id, grouping_keys, entered_at, entered_at_tx_id, metadata, payload
            FROM $tableName
            ORDER BY grouping_keys
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(segment.id.toString(), rs.getString("segment_id"))
            assertEquals("[10]", rs.getString("grouping_keys"))
            assertNull(rs.getString("entered_at"))
            assertEquals(0L, rs.getLong("entered_at_tx_id")) // this will be 0 since jdbc will convert the null to 0
            assertTrue(rs.wasNull())
            assertEquals(
                mapOf<String, Any>(
                    Pair("fieldA", "valueA"),
                    Pair("fieldB", 10L),
                ),
                PayloadSerialiser.decode(Json.parseToJsonElement(rs.getString("payload")))
            )

            rs.next()

            assertEquals(anotherSegment.id.toString(), rs.getString("segment_id"))
            assertEquals("""[20,"test_user",30]""", rs.getString("grouping_keys"))
            assertNull(rs.getString("entered_at"))
            assertEquals(0L, rs.getLong("entered_at_tx_id")) // this will be 0 since jdbc will convert the null to 0
            assertTrue(rs.wasNull())
            assertEquals(
                mapOf<String, Any>(
                    Pair("fieldT", "valueT"),
                    Pair("fieldS", 50L),
                ),
                PayloadSerialiser.decode(Json.parseToJsonElement(rs.getString("payload")))
            )

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given no segment data, when event batch saves, then save the new fields in repository and update complete flag`() {
        val nextMaxCurrentID = TestDataSource.getCurrentMaxTxId() + 1

        val anotherSegmentId = UUID.randomUUID()
        val anotherSegment = segment.copy(id = anotherSegmentId) // the other fields are not used so does not really matter

        repository.save(mapOf(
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

        TestDataSource.executeQuery("""
            SELECT segment_id, grouping_keys, entered_at, entered_at_tx_id, metadata, payload
            FROM $tableName
            ORDER BY grouping_keys
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(segment.id.toString(), rs.getString("segment_id"))
            assertEquals("[10]", rs.getString("grouping_keys"))
            assertEquals(now, rs.getTimestamp("entered_at", utc).toInstant())
            assertEquals(nextMaxCurrentID, rs.getLong("entered_at_tx_id"))
            assertEquals(
                mapOf<String, Any>(
                    Pair("fieldA", "valueA"),
                    Pair("fieldB", 10L),
                    Pair("fieldC", 3.14),
                ),
                PayloadSerialiser.decode(Json.parseToJsonElement(rs.getString("payload")))
            )

            rs.next()

            assertEquals(anotherSegment.id.toString(), rs.getString("segment_id"))
            assertEquals("""[20,"test_user",30]""", rs.getString("grouping_keys"))
            assertEquals(now, rs.getTimestamp("entered_at", utc).toInstant())
            assertEquals(nextMaxCurrentID, rs.getLong("entered_at_tx_id"))
            assertEquals(
                mapOf<String, Any>(
                    Pair("fieldD", "valueD"),
                    Pair("fieldE", 20L),
                    Pair("fieldF", 6.14),
                ),
                PayloadSerialiser.decode(Json.parseToJsonElement(rs.getString("payload")))
            )

            assertFalse(rs.next())
        }
    }

    @Test
    fun `given segment data, when event batch saves with new fields, then new fields are saved in repository and complete flag is set to true`() {
        val anotherSegmentId = UUID.randomUUID()
        val anotherSegment = segment.copy(id = anotherSegmentId) // the other fields are not used so does not really matter

        TestDataSource.executeUpdate("""
            INSERT INTO $tableName (segment_id, grouping_keys, metadata, payload)
            VALUES ('${segment.id}', '[10]', '{}'::jsonb, '{"fieldA": "valueA"}'::jsonb),
                ('${anotherSegment.id}', '[20,"test_user",30]', '{}'::jsonb, '{"fieldD": "valueD"}'::jsonb)
        """.trimIndent())

        repository.save(mapOf(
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

        TestDataSource.executeQuery("""
            SELECT segment_id, grouping_keys, entered_at, metadata, payload
            FROM $tableName
            ORDER BY grouping_keys
        """.trimIndent()).use { rs ->
            rs.next()

            assertEquals(segment.id.toString(), rs.getString("segment_id"))
            assertEquals("[10]", rs.getString("grouping_keys"))
            assertEquals(now, rs.getTimestamp("entered_at", utc).toInstant())
            assertEquals(
                mapOf<String, Any>(
                    Pair("fieldA", "valueA"),
                    Pair("fieldB", 10L),
                    Pair("fieldC", 3.14),
                ),
                PayloadSerialiser.decode(Json.parseToJsonElement(rs.getString("payload")))
            )

            rs.next()

            assertEquals(anotherSegment.id.toString(), rs.getString("segment_id"))
            assertEquals("""[20,"test_user",30]""", rs.getString("grouping_keys"))
            assertEquals(now, rs.getTimestamp("entered_at", utc).toInstant())
            assertEquals(
                mapOf<String, Any>(
                    Pair("fieldD", "valueD"),
                    Pair("fieldE", 20L),
                    Pair("fieldF", 6.14),
                ),
                PayloadSerialiser.decode(Json.parseToJsonElement(rs.getString("payload")))
            )

            assertFalse(rs.next())
        }
    }

}

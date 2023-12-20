package com.siliconatom.achilles.segmentprocessor.postgresrepository

import com.siliconatom.achilles.common.FakeTimeService
import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.contract.domain.ContractFieldType
import com.siliconatom.achilles.segment.domain.*
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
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

    private lateinit var dataSource: DataSource

    private val now = Instant.now()
    private val timeService = FakeTimeService(now)
    private val utc = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of("UTC")))

    @BeforeEach
    fun setup() {
        dataSource = TestDataSource.prepare()
        repository = PostgresRepository(dataSource, timeService)
        PostgresRepository.initialiseSegmentTable(dataSource, segment)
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

    @Nested
    inner class TableInitialisationTests {

        @BeforeEach
        fun setup() {
            /// make sure we clear out all data
            dataSource = TestDataSource.prepare()
        }

        @Test
        fun `given table does not exist, when checking isSegmentTableInitialised, then return false`() {
            assertFalse(PostgresRepository.isSegmentTableInitialised(dataSource, segment))
        }

        @Test
        fun `given table does exist, when checking isSegmentTableInitialised, then return true`() {
            TestDataSource.executeUpdate("""
                CREATE TABLE $SEGMENT_PROCESSOR_SCHEMA."${segment.id}"
                (
                    fieldGK BIGINT NOT NULL,
                    __is_complete BOOLEAN NOT NULL,
                    fieldA TEXT,
                    fieldB BIGINT,
                    fieldC DECIMAL,
                    PRIMARY KEY (fieldGK)
                )
            """.trimIndent())

            assertTrue(PostgresRepository.isSegmentTableInitialised(dataSource, segment))
        }

        @Test
        fun `given table does not exist, when using initialiseSegmentTable, then initialise table with correct columns`() {
            PostgresRepository.initialiseSegmentTable(dataSource, segment)

            TestDataSource.executeQuery("""
                SELECT column_name, is_nullable, data_type
                FROM information_schema.columns
                WHERE table_schema = '$SEGMENT_PROCESSOR_SCHEMA'
                    AND table_name = '${segment.id}'
                ORDER BY ordinal_position ASC
            """.trimIndent()).use { rs ->
                rs.next()
                assertEquals("__tx_version", rs.getString("column_name"))
                assertFalse(rs.getBoolean("is_nullable"))
                assertEquals("bigint", rs.getString("data_type"))

                rs.next()
                assertEquals("fieldGK", rs.getString("column_name"))
                assertFalse(rs.getBoolean("is_nullable"))
                assertEquals("bigint", rs.getString("data_type"))

                rs.next()
                assertEquals("__is_complete", rs.getString("column_name"))
                assertFalse(rs.getBoolean("is_nullable"))
                assertEquals("boolean", rs.getString("data_type"))

                rs.next()
                assertEquals("fieldA", rs.getString("column_name"))
                assertTrue(rs.getBoolean("is_nullable"))
                assertEquals("text", rs.getString("data_type"))

                rs.next()
                assertEquals("fieldB", rs.getString("column_name"))
                assertTrue(rs.getBoolean("is_nullable"))
                assertEquals("bigint", rs.getString("data_type"))

                rs.next()
                assertEquals("fieldC", rs.getString("column_name"))
                assertTrue(rs.getBoolean("is_nullable"))
                assertEquals("numeric", rs.getString("data_type"))

                assertFalse(rs.next())
            }
        }

    }

}
package com.siliconatom.achilles.segmentprocessor.domain

import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.contract.domain.ContractFieldType
import com.siliconatom.achilles.segment.domain.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.util.*
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CommandHandlerTest {

    private lateinit var commandHandler: CommandHandler
    private lateinit var repository: InMemorySegmentProcessorRepository

    private val segmentId = UUID.randomUUID()
    private lateinit var segmentMain: Segment
    private val groupingKeysConstraints = listOf(SegmentGroupingKey(ContractField("fieldGK", ContractFieldType.STRING)))
    private val groupingKeysUser1 = listOf("user1")

    private val contractId = UUID.randomUUID()

    @BeforeEach
    fun setup() {
        segmentMain = Segment(
            segmentId,
            "segment name 1",
            "segment description 1",
            groupingKeysConstraints,
            entryConstraintFields = setOf(
                SegmentConstraint(
                    contractId.toString(),
                    ContractField("fieldA", ContractFieldType.STRING),
                    SegmentConstraintOperator.EQUAL,
                    "valueA",
                ),
                SegmentConstraint(
                    contractId.toString(),
                    ContractField("fieldB", ContractFieldType.STRING),
                    SegmentConstraintOperator.EQUAL,
                    "valueB",
                ),
            ),
            exitConstraintFields = emptySet(),
        )

        repository = InMemorySegmentProcessorRepository()
        commandHandler = CommandHandler(repository, segmentMain)
    }

    @Test
    fun `given no field events, when event progresses, then save the new fields in repository`() {
        val command = ProcessEventCommand(contractId, mapOf(
            Pair("fieldGK", "user1"),
            Pair("fieldA", "valueA"),
        ))

        commandHandler.handle(command)

        val expected = mapOf(Pair("$contractId.fieldA", "valueA"))
        val actual = repository.getGroupingKeyMap(segmentId, groupingKeysUser1)

        assertEquals(expected, actual?.eventPayload)
    }

    @Test
    fun `given no field events, when event does not match any constraints, then do not save any progress`() {
        val command = ProcessEventCommand(contractId, mapOf(
            Pair("fieldGK", "user1"),
            Pair("some_field", "valueA"),
        ))

        commandHandler.handle(command)

        val actual = repository.getGroupingKeyMap(segmentId, groupingKeysUser1)

        assertNull(actual)
    }

    @Test
    fun `given field events, when event progresses with new fields only, then new fields are saved in repository`() {
        repository.setGroupingKeyMap(segmentId, groupingKeysUser1, mapOf(Pair("$contractId.fieldA", "valueA")))

        segmentMain = segmentMain.copy(
            entryConstraintFields = setOf(
                *segmentMain.entryConstraintFields.toTypedArray(),
                SegmentConstraint(
                    contractId.toString(),
                    ContractField("fieldTemp", ContractFieldType.STRING),
                    SegmentConstraintOperator.EQUAL,
                    "valueTemp",
                ),
            )
        )
        commandHandler = CommandHandler(repository, segmentMain)

        val command = ProcessEventCommand(contractId, mapOf(
            Pair("fieldGK", "user1"),
            Pair("fieldTemp", "valueTemp"),
        ))

        commandHandler.handle(command)

        val expected = mapOf(
            Pair("$contractId.fieldA", "valueA"),
            Pair("$contractId.fieldTemp", "valueTemp"),
        )
        val actual = repository.getGroupingKeyMap(segmentId, groupingKeysUser1)

        assertEquals(expected, actual?.eventPayload)
    }

    @Test
    fun `given field events, when event progresses with old and new fields, then old fields are retained and new fields are saved in repository`() {
        repository.setGroupingKeyMap(segmentId, groupingKeysUser1, mapOf(Pair("$contractId.fieldA", "valueA")))

        segmentMain = segmentMain.copy(
            entryConstraintFields = setOf(
                *segmentMain.entryConstraintFields.toTypedArray(),
                SegmentConstraint(
                    contractId.toString(),
                    ContractField("fieldTemp", ContractFieldType.STRING),
                    SegmentConstraintOperator.EQUAL,
                    "valueTemp",
                ),
            )
        )
        commandHandler = CommandHandler(repository, segmentMain)

        val command = ProcessEventCommand(contractId, mapOf(
            Pair("fieldGK", "user1"),
            Pair("fieldTemp", "valueTemp"),
            Pair("fieldA", "valueDoNotUse"),
        ))

        commandHandler.handle(command)

        val expected = mapOf(
            Pair("$contractId.fieldA", "valueA"),
            Pair("$contractId.fieldTemp", "valueTemp"),
        )
        val actual = repository.getGroupingKeyMap(segmentId, groupingKeysUser1)

        assertEquals(expected, actual?.eventPayload)
    }

    @Test
    fun `given no events, when event is saved, then fields are saved in repository and completed is set to true`() {
        val command = ProcessEventCommand(contractId, mapOf(
            Pair("fieldGK", "user1"),
            Pair("fieldA", "valueA"),
            Pair("fieldB", "valueB"),
        ))

        commandHandler.handle(command)

        val expectedData = mapOf(
            Pair("$contractId.fieldA", "valueA"),
            Pair("$contractId.fieldB", "valueB"),
        )
        val actualData = repository.getGroupingKeyMap(segmentId, groupingKeysUser1)

        assertEquals(expectedData, actualData?.eventPayload)
        assertTrue(repository.isGroupingKeyCompleted(segmentId, groupingKeysUser1))
    }

    @Test
    fun `given field events, when event is saved, then old field values are retained and new fields are saved in repository and completed is set to true`() {
        repository.setGroupingKeyMap(segmentId, groupingKeysUser1, mapOf(Pair("$contractId.fieldA", "valueA")))

        val command = ProcessEventCommand(contractId, mapOf(
            Pair("fieldGK", "user1"),
            Pair("fieldA", "valueDoNotUse"),
            Pair("fieldB", "valueB"),
        ))

        commandHandler.handle(command)

        val expectedData = mapOf(
            Pair("$contractId.fieldA", "valueA"),
            Pair("$contractId.fieldB", "valueB"),
        )
        val actualData = repository.getGroupingKeyMap(segmentId, groupingKeysUser1)

        assertEquals(expectedData, actualData?.eventPayload)
        assertTrue(repository.isGroupingKeyCompleted(segmentId, groupingKeysUser1))
    }

    @Test
    fun `given no events, when event is saved in multiple segments, then multiple grouping keys values are saved`() {
        val segmentIdSecondary = UUID.randomUUID()
        val segmentSecondary = Segment(
            segmentIdSecondary,
            "segment name 2",
            "segment description 2",
            groupingKeysConstraints,
            entryConstraintFields = setOf(
                SegmentConstraint(
                    contractId.toString(),
                    ContractField("fieldC", ContractFieldType.STRING),
                    SegmentConstraintOperator.EQUAL,
                    "valueC",
                ),
            ),
            exitConstraintFields = emptySet(),
        )
        commandHandler = CommandHandler(repository, segmentMain, segmentSecondary)

        val command = ProcessEventCommand(contractId, mapOf(
            Pair("fieldGK", "user1"),
            Pair("fieldA", "valueA"),
            Pair("fieldB", "valueB"),
            Pair("fieldC", "valueC"),
        ))

        commandHandler.handle(command)

        val expectedDataMain = mapOf(
            Pair("$contractId.fieldA", "valueA"),
            Pair("$contractId.fieldB", "valueB"),
        )
        val actualDataMain = repository.getGroupingKeyMap(segmentId, groupingKeysUser1)
        assertEquals(expectedDataMain, actualDataMain?.eventPayload)
        assertTrue(repository.isGroupingKeyCompleted(segmentId, groupingKeysUser1))

        val expectedDataSecondary = mapOf(
            Pair("$contractId.fieldC", "valueC"),
        )
        val actualDataSecondary = repository.getGroupingKeyMap(segmentIdSecondary, groupingKeysUser1)
        assertEquals(expectedDataSecondary, actualDataSecondary?.eventPayload)
        assertTrue(repository.isGroupingKeyCompleted(segmentIdSecondary, groupingKeysUser1))
    }

    @Test
    fun `given 2 segments, when grouping key only matches 1, then events are only saved for the matching segment`() {
        val segmentIdSecondary = UUID.randomUUID()
        val groupingKeysConstraintsSecondary = listOf(SegmentGroupingKey(ContractField("fieldSkip", ContractFieldType.STRING)))
        val segmentSecondary = Segment(
            segmentIdSecondary,
            "segment name 2",
            "segment description 2",
            groupingKeysConstraintsSecondary,
            entryConstraintFields = setOf(
                SegmentConstraint(
                    contractId.toString(),
                    ContractField("fieldC", ContractFieldType.STRING),
                    SegmentConstraintOperator.EQUAL,
                    "valueC",
                ),
            ),
            exitConstraintFields = emptySet(),
        )
        commandHandler = CommandHandler(repository, segmentMain, segmentSecondary)

        val command = ProcessEventCommand(contractId, mapOf(
            Pair("fieldGK", "user1"),
            Pair("fieldA", "valueA"),
            Pair("fieldB", "valueB"),
            Pair("fieldC", "valueC"),
        ))

        commandHandler.handle(command)

        val expectedDataMain = mapOf(
            Pair("$contractId.fieldA", "valueA"),
            Pair("$contractId.fieldB", "valueB"),
        )
        val actualDataMain = repository.getGroupingKeyMap(segmentId, groupingKeysUser1)
        assertEquals(expectedDataMain, actualDataMain?.eventPayload)
        assertTrue(repository.isGroupingKeyCompleted(segmentId, groupingKeysUser1))

        val actualDataSecondary = repository.getGroupingKeyMap(segmentIdSecondary, groupingKeysUser1)
        assertNull(actualDataSecondary)
        assertFalse(repository.isGroupingKeyCompleted(segmentIdSecondary, groupingKeysUser1))
    }

    @Test
    fun `given segment exists with contractId constraint, when another contractId is provided with same fields, then do nothing`() {
        val anotherContractId = UUID.randomUUID()
        val command = ProcessEventCommand(anotherContractId, mapOf(
            Pair("fieldGK", "user1"),
            Pair("fieldA", "valueA"),
        ))

        commandHandler.handle(command)

        val actual = repository.getGroupingKeyMap(segmentId, groupingKeysUser1)

        assertNull(actual)
    }

    @Test
    fun `given segment does not exist, when progressing event with a stateful field, then progress field and maintain state too`() {
        segmentMain = segmentMain.copy(
            entryConstraintFields = setOf(
                *segmentMain.entryConstraintFields.toTypedArray(),
                SegmentConstraint(
                    contractId.toString(),
                    ContractField("fieldTemp", ContractFieldType.INTEGER),
                    SegmentConstraintOperator.SUM_GREATER_THAN,
                    "100",
                ),
            )
        )
        repository = InMemorySegmentProcessorRepository()
        commandHandler = CommandHandler(repository, segmentMain)

        val command = ProcessEventCommand(contractId, mapOf(
            Pair("fieldGK", "user1"),
            Pair("fieldA", "valueA"),
            Pair("fieldB", "valueB"),
            Pair("fieldTemp", 50L),
        ))

        commandHandler.handle(command)

        val expected = SegmentGroupPayloadResult(
            eventPayload = mapOf(
                Pair("$contractId.fieldA", "valueA"),
                Pair("$contractId.fieldB", "valueB"),
            ),
            statePayload = mapOf(Pair("$contractId.fieldTemp", 50L))
        )
        val actual = repository.getGroupingKeyMap(segmentId, groupingKeysUser1)

        assertEquals(expected, actual)
    }

    @Test
    fun `given segment does exist, when progressing event with a stateful field, then progress field and update state too`() {
        segmentMain = segmentMain.copy(
            entryConstraintFields = setOf(
                *segmentMain.entryConstraintFields.toTypedArray(),
                SegmentConstraint(
                    contractId.toString(),
                    ContractField("fieldTemp", ContractFieldType.INTEGER),
                    SegmentConstraintOperator.SUM_GREATER_THAN,
                    "100",
                ),
            )
        )
        repository = InMemorySegmentProcessorRepository()
        commandHandler = CommandHandler(repository, segmentMain)

        repository.setGroupingKeyMap(
            segmentId,
            groupingKeysUser1,
            data = mapOf(Pair("$contractId.fieldA", "valueA")),
            state = mapOf(Pair("$contractId.fieldTemp", 25L))
        )

        val command = ProcessEventCommand(contractId, mapOf(
            Pair("fieldGK", "user1"),
            Pair("fieldA", "valueA"),
            Pair("fieldB", "valueB"),
            Pair("fieldTemp", 50L),
        ))

        commandHandler.handle(command)

        val expected = SegmentGroupPayloadResult(
            eventPayload = mapOf(
                Pair("$contractId.fieldA", "valueA"),
                Pair("$contractId.fieldB", "valueB"),
            ),
            statePayload = mapOf(Pair("$contractId.fieldTemp", 75L))
        )
        val actual = repository.getGroupingKeyMap(segmentId, groupingKeysUser1)

        assertEquals(expected, actual)
    }

    @Test
    fun `given segment does exist, when progressing with only a state update, then only the state field is updated`() {
        segmentMain = segmentMain.copy(
            entryConstraintFields = setOf(
                *segmentMain.entryConstraintFields.toTypedArray(),
                SegmentConstraint(
                    contractId.toString(),
                    ContractField("fieldTemp", ContractFieldType.INTEGER),
                    SegmentConstraintOperator.SUM_GREATER_THAN,
                    "100",
                ),
            )
        )
        repository = InMemorySegmentProcessorRepository()
        commandHandler = CommandHandler(repository, segmentMain)

        val command = ProcessEventCommand(contractId, mapOf(
            Pair("fieldGK", "user1"),
            Pair("fieldA", "valueFalse"),
            Pair("fieldB", "valueFalse"),
            Pair("fieldTemp", 50L),
        ))

        commandHandler.handle(command)

        val expected = SegmentGroupPayloadResult(
            eventPayload = emptyMap(),
            statePayload = mapOf(Pair("$contractId.fieldTemp", 50L))
        )
        val actual = repository.getGroupingKeyMap(segmentId, groupingKeysUser1)

        assertEquals(expected, actual)
    }

    @Nested
    inner class WithMixedEntryAndExitOperators {
        @BeforeEach
        fun setup() {
            segmentMain = segmentMain.copy(
                entryConstraintFields = setOf(
                    *segmentMain.entryConstraintFields.toTypedArray(),
                    SegmentConstraint(
                        contractId.toString(),
                        ContractField("fieldSumGT", ContractFieldType.INTEGER),
                        SegmentConstraintOperator.SUM_GREATER_THAN,
                        "50",
                    ),
                    SegmentConstraint(
                        contractId.toString(),
                        ContractField("fieldSumLT", ContractFieldType.INTEGER),
                        SegmentConstraintOperator.SUM_LESS_THAN,
                        "100",
                    ),
                ),
            )
            repository = InMemorySegmentProcessorRepository()
            commandHandler = CommandHandler(repository, segmentMain)
        }

        @Test
        fun `given segment does not exist, when mixed stateful and stateless fields are calculate and all enter, then save fields and progress fields and set ENTERED status for the grouping key`() {
            val command = ProcessEventCommand(contractId, mapOf(
                Pair("fieldGK", "user1"),
                Pair("fieldA", "valueA"),
                Pair("fieldB", "valueB"),
                Pair("fieldSumGT", 55L),
                Pair("fieldSumLT", 55L),
            ))

            commandHandler.handle(command)

            val expected = SegmentGroupPayloadResult(
                eventPayload = mapOf(
                    Pair("$contractId.fieldA", "valueA"),
                    Pair("$contractId.fieldB", "valueB"),
                    Pair("$contractId.fieldSumGT", 55L),
                    Pair("$contractId.fieldSumLT", 55L),
                ),
                statePayload = mapOf(
                    Pair("$contractId.fieldSumGT", 55L),
                    Pair("$contractId.fieldSumLT", 55L),
                )
            )
            val actual = repository.getGroupingKeyMap(segmentId, groupingKeysUser1)
            assertEquals(expected, actual)

            assertEquals(SegmentGroupCurrentStatus.ENTERED, repository.getGroupingKeyCurrentStatus(segmentId, groupingKeysUser1))
        }

        @Test
        fun `given segment does not exist, when mixed stateful and stateless fields are calculate and some enter, then progress field and set PENDING status for the grouping key`() {
            val command = ProcessEventCommand(contractId, mapOf(
                Pair("fieldGK", "user1"),
                Pair("fieldA", "notEqualA"),
                Pair("fieldB", "notEqualB"),
                Pair("fieldSumGT", 55L),
                Pair("fieldSumLT", 55L),
            ))

            commandHandler.handle(command)

            val expected = SegmentGroupPayloadResult(
                eventPayload = mapOf(
                    Pair("$contractId.fieldSumGT", 55L),
                    Pair("$contractId.fieldSumLT", 55L),
                ),
                statePayload = mapOf(
                    Pair("$contractId.fieldSumGT", 55L),
                    Pair("$contractId.fieldSumLT", 55L),
                )
            )
            val actual = repository.getGroupingKeyMap(segmentId, groupingKeysUser1)
            assertEquals(expected, actual)

            assertEquals(SegmentGroupCurrentStatus.PENDING, repository.getGroupingKeyCurrentStatus(segmentId, groupingKeysUser1))
        }

        @Test
        fun `given segment does exist in pending state, when mixed stateful and stateless fields are calculate grouping key enters, then save fields and progress state fields and set ENTERED status for the grouping key`() {
            repository.setGroupingKeyMap(
                segmentId,
                groupingKeysUser1,
                data = mapOf(
                    Pair("$contractId.fieldB", "valueB"),
                    Pair("$contractId.fieldSumLT", 20L),
                ),
                state = mapOf(
                    Pair("$contractId.fieldSumGT", 25L),
                    Pair("$contractId.fieldSumLT", 30L),
                )
            )

            val command = ProcessEventCommand(contractId, mapOf(
                Pair("fieldGK", "user1"),
                Pair("fieldA", "valueA"),
                Pair("fieldSumGT", 55L),
                Pair("fieldSumLT", 10L),
            ))

            commandHandler.handle(command)

            val expected = SegmentGroupPayloadResult(
                eventPayload = mapOf(
                    Pair("$contractId.fieldA", "valueA"),
                    Pair("$contractId.fieldB", "valueB"),
                    Pair("$contractId.fieldSumGT", 80L),
                    Pair("$contractId.fieldSumLT", 20L),
                ),
                statePayload = mapOf(
                    Pair("$contractId.fieldSumGT", 80L),
                    Pair("$contractId.fieldSumLT", 40L),
                )
            )
            val actual = repository.getGroupingKeyMap(segmentId, groupingKeysUser1)
            assertEquals(expected, actual)

            assertEquals(SegmentGroupCurrentStatus.ENTERED, repository.getGroupingKeyCurrentStatus(segmentId, groupingKeysUser1))
        }

        @Test
        fun `given segment does exist in entered state, when mixed stateful and stateless fields are calculate grouping key maintains entry, then progress state fields and set ENTERED status for the grouping key`() {
            repository.setGroupingKeyMap(
                segmentId,
                groupingKeysUser1,
                data = mapOf(
                    Pair("$contractId.fieldA", "valueA"),
                    Pair("$contractId.fieldB", "valueB"),
                    Pair("$contractId.fieldSumGT", 60L),
                    Pair("$contractId.fieldSumLT", 20L),
                ),
                state = mapOf(
                    Pair("$contractId.fieldSumGT", 80L),
                    Pair("$contractId.fieldSumLT", 30L),
                )
            )
            repository.setGroupingKeyStatus(segmentId, groupingKeysUser1, SegmentGroupCurrentStatus.ENTERED)

            val command = ProcessEventCommand(contractId, mapOf(
                Pair("fieldGK", "user1"),
                Pair("fieldSumGT", 50L),
                Pair("fieldSumLT", 10L),
            ))

            commandHandler.handle(command)

            val expected = SegmentGroupPayloadResult(
                eventPayload = mapOf(
                    Pair("$contractId.fieldA", "valueA"),
                    Pair("$contractId.fieldB", "valueB"),
                    Pair("$contractId.fieldSumGT", 60L),
                    Pair("$contractId.fieldSumLT", 20L),
                ),
                statePayload = mapOf(
                    Pair("$contractId.fieldSumGT", 130L),
                    Pair("$contractId.fieldSumLT", 40L),
                )
            )
            val actual = repository.getGroupingKeyMap(segmentId, groupingKeysUser1)
            assertEquals(expected, actual)

            assertEquals(SegmentGroupCurrentStatus.ENTERED, repository.getGroupingKeyCurrentStatus(segmentId, groupingKeysUser1))
        }

        @Test
        fun `given segment does exist in entered state, when mixed stateful and stateless fields are calculate grouping key exits segment, then save fields and progress state fields and set EXITED status for the grouping key`() {
            repository.setGroupingKeyMap(
                segmentId,
                groupingKeysUser1,
                data = mapOf(
                    Pair("$contractId.fieldA", "valueA"),
                    Pair("$contractId.fieldB", "valueB"),
                    Pair("$contractId.fieldSumGT", 60L),
                    Pair("$contractId.fieldSumLT", 20L),
                ),
                state = mapOf(
                    Pair("$contractId.fieldSumGT", 80L),
                    Pair("$contractId.fieldSumLT", 30L),
                )
            )
            repository.setGroupingKeyStatus(segmentId, groupingKeysUser1, SegmentGroupCurrentStatus.ENTERED)

            val command = ProcessEventCommand(contractId, mapOf(
                Pair("fieldGK", "user1"),
                Pair("fieldSumGT", 50L),
                Pair("fieldSumLT", 80L),
            ))

            commandHandler.handle(command)

            val expected = SegmentGroupPayloadResult(
                eventPayload = mapOf(
                    Pair("$contractId.fieldA", "valueA"),
                    Pair("$contractId.fieldB", "valueB"),
                    Pair("$contractId.fieldSumGT", 60L),
                    Pair("$contractId.fieldSumLT", 20L),
                ),
                statePayload = mapOf(
                    Pair("$contractId.fieldSumGT", 130L),
                    Pair("$contractId.fieldSumLT", 110L),
                )
            )
            val actual = repository.getGroupingKeyMap(segmentId, groupingKeysUser1)
            assertEquals(expected, actual)

            assertEquals(SegmentGroupCurrentStatus.EXITED, repository.getGroupingKeyCurrentStatus(segmentId, groupingKeysUser1))
        }
    }

}

package com.siliconatom.achilles.segment.domain

import kotlinx.serialization.Serializable

const val SEGMENT_STREAM = "SEGMENT"

enum class SegmentEvents {
    CREATE_SEGMENT_EVENT,
    GROUPING_KEY_ADDED_EVENT,
    ADD_CONSTRAINT_EVENT,
    SET_CONSTRAINT_RULES_ENGINE_EVENT,
}

@Serializable
data class SegmentCreatedEvent(
    val name: String,
    val description: String,
)

@Serializable
data class SegmentGroupingKeyAddedEvent(
    val groupingKeys: List<SegmentGroupingKey>,
)

@Serializable
data class SegmentAddEntryConstraintEvent(
    val constraint: SegmentConstraint,
)

@Serializable
data class SegmentSetConstraintRulesEngineEvent(
    val rules: List<ConstraintRule>,
)

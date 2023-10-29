package com.siliconatom.achilles.segment.domain

import com.siliconatom.achilles.contract.domain.ContractField
import kotlinx.serialization.Serializable

sealed interface SegmentConstraintOperator

enum class SegmentConstraintOperatorInteger: SegmentConstraintOperator {
    EQUAL,
    NOT_EQUAL,
    GREATER_THAN,
    LESS_THAN,
    GREATER_THAN_OR_EQUAL,
    LESS_THAN_OR_EQUAL,
}

enum class SegmentConstraintOperatorDecimal: SegmentConstraintOperator {
    EQUAL,
    NOT_EQUAL,
    GREATER_THAN,
    LESS_THAN,
    GREATER_THAN_OR_EQUAL,
    LESS_THAN_OR_EQUAL,
}

enum class SegmentConstraintOperatorString: SegmentConstraintOperator {
    EQUAL,
    NOT_EQUAL,
}

@Serializable
data class SegmentConstraint(
    val contractId: String,
    val contractField: ContractField,
    val operator: SegmentConstraintOperator,
    val value: String,
)

@Serializable
data class SegmentGroupingKey(
    val contractId: String,
    val contractField: ContractField,
)

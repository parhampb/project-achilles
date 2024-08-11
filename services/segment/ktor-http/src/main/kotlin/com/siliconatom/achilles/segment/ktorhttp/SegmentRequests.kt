package com.siliconatom.achilles.segment.ktorhttp

import com.siliconatom.achilles.contract.domain.ContractField
import com.siliconatom.achilles.segment.domain.*
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class CreateSegmentRequest(
    val name: String,
    val description: String,
) {
    fun toCommand() = CreateSegmentCommand(name, description)
}

@Serializable
data class SetSegmentGroupingKeysRequest(
    val groupingKeys: List<SegmentGroupingKey>,
) {
    fun toCommand(segmentId: UUID) = SetSegmentGroupingKeysCommand(segmentId, groupingKeys)
}

@Serializable
data class UpdateSegmentConstraintsRequest(
    val addedConstraints: List<SegmentConstraintModelRequest>,
)

@Serializable
data class SegmentConstraintModelRequest(
    val contractId: String,
    val contractField: ContractField,
    val operator: SegmentConstraintOperator,
    val value: String,
)

@Serializable
data class UpdateSegmentConstraintRulesRequest(
    val rules: List<ConstraintRule>,
) {
    fun toCommand(segmentId: UUID) = SetConstraintRulesEngineCommand(segmentId, rules)
}

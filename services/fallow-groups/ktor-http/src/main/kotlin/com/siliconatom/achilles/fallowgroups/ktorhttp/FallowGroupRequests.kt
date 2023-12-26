package com.siliconatom.achilles.fallowgroups.ktorhttp

import com.siliconatom.achilles.fallowgroups.domain.CreateFallowGroupCommand
import com.siliconatom.achilles.fallowgroups.domain.SetInclusionPercentageCommand
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class CreateFallowGroupRequest(
    val name: String,
    val description: String,
    val segmentId: String,
) {
    fun toCommand() = CreateFallowGroupCommand(name, description, UUID.fromString(segmentId))
}

@Serializable
data class SetInclusionPercentageRequest(
    val percentageInclusion: UInt,
    val randomSeed: Long,
) {
    fun toCommand(fallowGroupId: UUID) = SetInclusionPercentageCommand(fallowGroupId, percentageInclusion, randomSeed)
}

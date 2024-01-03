package com.siliconatom.achilles.fallowgroups.domain

import kotlinx.serialization.Serializable
import java.util.Random

enum class DecideModelOutcome {
    EXCLUDED,
    INCLUDED,
}

@Serializable
data class DecideModel(
    val outcome: DecideModelOutcome,
    val percentage: UInt,
)

interface RandomInclusionDecider {
    fun decide(inclusionPercentage: UInt): DecideModel
}

class RandomInclusionDeciderImpl: RandomInclusionDecider {

    private val random = Random()

    override fun decide(inclusionPercentage: UInt): DecideModel {
        if (inclusionPercentage > 100u) throw IllegalArgumentException()

        val percentage = (random.nextInt(100) + 1).toUInt() // the plus makes it 1 to 100 instead of 0 to 99

        val outcome = if (percentage <= inclusionPercentage) DecideModelOutcome.INCLUDED else DecideModelOutcome.EXCLUDED

        return DecideModel(outcome, percentage)
    }

}

package com.siliconatom.achilles.fallowgroups.domain

class FakeRandomInclusionDecider: RandomInclusionDecider {

    private var index = 0
    private val seededDecideModels = mutableListOf<DecideModel>()

    override fun decide(inclusionPercentage: UInt): DecideModel {
        return seededDecideModels[index++]
    }

    fun addSeededDecideModels(items: List<DecideModel>) {
        seededDecideModels.addAll(items)
    }
}

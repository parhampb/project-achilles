package com.siliconatom.achilles.fallowgroups.domain

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.RepeatedTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertTrue

class RandomInclusionDeciderImplTest {

    private lateinit var randomInclusionDeciderImpl: RandomInclusionDeciderImpl

    @BeforeEach
    fun setup() {
        randomInclusionDeciderImpl = RandomInclusionDeciderImpl()
    }

    @Test
    fun `when inclusion percentage higher than 100, then throw IllegalArgumentException`() {
        val e = assertThrows<IllegalArgumentException> { randomInclusionDeciderImpl.decide(inclusionPercentage = 101u) }
    }

    @RepeatedTest(value = 1_000)
    fun `when inclusion percentage of 50 provided, then ensure percentage is between 1 and 100`() {
        val model = randomInclusionDeciderImpl.decide(inclusionPercentage = 50u)
        assertTrue(model.percentage <= 100u)
        assertTrue(model.percentage > 0u)
    }

}

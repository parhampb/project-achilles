package com.siliconatom.achilles.common

import java.time.Instant

interface TimeService {
    fun now(): Instant
}

class TimeServiceImpl: TimeService {
    override fun now(): Instant = Instant.now()
}

class FakeTimeService(
    private val now: Instant,
): TimeService {

    override fun now(): Instant = now
}

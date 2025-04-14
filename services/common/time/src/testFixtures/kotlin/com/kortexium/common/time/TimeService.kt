package com.kortexium.common.time

import java.time.Instant

class FakeTimeService(
    private val now: Instant,
): TimeService {

    override fun now(): Instant = now
}

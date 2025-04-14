package com.kortexium.common.time

import java.time.Instant

interface TimeService {
    fun now(): Instant
}

class TimeServiceImpl: TimeService {
    override fun now(): Instant = Instant.now()
}

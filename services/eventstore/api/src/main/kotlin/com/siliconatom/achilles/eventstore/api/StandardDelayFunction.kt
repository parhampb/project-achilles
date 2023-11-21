package com.siliconatom.achilles.eventstore.api

import java.time.Duration

typealias DelayFunction = (retryCount: Int) -> Duration

object StandardDelayFunction {
    val delay: DelayFunction = {
        when (it) {
            0 -> Duration.ZERO
            in 1 .. 5 -> Duration.ofMillis(500)
            in 6 .. 10 -> Duration.ofSeconds(1)
            in 10 .. 100 -> Duration.ofSeconds(10)
            in 101 .. 1000 -> Duration.ofMinutes(1)
            else -> Duration.ofMinutes(10)
        }
    }
}
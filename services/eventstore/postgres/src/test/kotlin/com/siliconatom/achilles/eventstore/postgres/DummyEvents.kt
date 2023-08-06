package com.siliconatom.achilles.eventstore.postgres

import kotlinx.serialization.Serializable

enum class DummyEventType {
    BASIC,
    BASIC2,
}

@Serializable
data class BasicEvent(
    val payloadStr: String
)

package com.siliconatom.achilles.eventstore.api

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EmptySource

class StreamEnclosedEnvelopeTest {

    private val streamType = "type"
    private val streamId = "id"
    private val envelope = PersistedEventEnvelope(
        InMemoryBookmark(position = 0,),
        "event",
        version = 1u,
        "payload"
    )

    @ParameterizedTest
    @EmptySource
    fun `given empty streamType, when building envelope, then throw IllegalArgumentException`(streamType: String) {
        val e = assertThrows<IllegalArgumentException> { StreamEnclosedEnvelope(streamType, streamId, envelope) }
        assertEquals("streamType must be a non blank string", e.message)
    }

    @ParameterizedTest
    @EmptySource
    fun `given empty streamId, when building envelope, then throw IllegalArgumentException`(streamId: String) {
        val e = assertThrows<IllegalArgumentException> { StreamEnclosedEnvelope(streamType, streamId, envelope) }
        assertEquals("streamId must be a non blank string", e.message)
    }

}
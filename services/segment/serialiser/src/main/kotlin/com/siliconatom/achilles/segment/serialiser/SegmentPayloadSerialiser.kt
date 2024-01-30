package com.siliconatom.achilles.segment.serialiser

import com.siliconatom.achilles.eventstore.api.SerialiserPayload
import com.siliconatom.achilles.segment.domain.*
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

class SegmentPayloadSerialiser: SerialiserPayload {

    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    override fun encode(streamType: String, eventType: String, payload: Any): String {
        return when (SegmentEvents.valueOf(eventType)) {
            SegmentEvents.CREATE_SEGMENT_EVENT -> json.encodeToString(SegmentCreatedEvent.serializer(), payload as SegmentCreatedEvent)
            SegmentEvents.GROUPING_KEY_ADDED_EVENT -> json.encodeToString(SegmentGroupingKeyAddedEvent.serializer(), payload as SegmentGroupingKeyAddedEvent)
            SegmentEvents.ADD_ENTRY_CONSTRAINT_EVENT -> json.encodeToString(SegmentAddEntryConstraintEvent.serializer(), payload as SegmentAddEntryConstraintEvent)
            SegmentEvents.ADD_EXIT_CONSTRAINT_EVENT -> json.encodeToString(SegmentAddExitConstraintEvent.serializer(), payload as SegmentAddExitConstraintEvent)
        }
    }

    override fun decode(streamType: String, eventType: String, payload: String): Any {
        return when (eventType) {
            SegmentEvents.CREATE_SEGMENT_EVENT.name -> json.decodeFromString(SegmentCreatedEvent.serializer(), payload)
            SegmentEvents.GROUPING_KEY_ADDED_EVENT.name -> json.decodeFromString(SegmentGroupingKeyAddedEvent.serializer(), payload)
            SegmentEvents.ADD_ENTRY_CONSTRAINT_EVENT.name -> json.decodeFromString(SegmentAddEntryConstraintEvent.serializer(), payload)
            SegmentEvents.ADD_EXIT_CONSTRAINT_EVENT.name -> json.decodeFromString(SegmentAddExitConstraintEvent.serializer(), payload)
            else -> throw IllegalArgumentException()
        }
    }

}
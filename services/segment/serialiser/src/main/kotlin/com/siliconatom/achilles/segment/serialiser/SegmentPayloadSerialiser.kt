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
            SegmentEvents.ADD_CONSTRAINT_EVENT -> json.encodeToString(SegmentAddEntryConstraintEvent.serializer(), payload as SegmentAddEntryConstraintEvent)
            SegmentEvents.SET_CONSTRAINT_RULES_ENGINE_EVENT -> json.encodeToString(SegmentSetConstraintRulesEngineEvent.serializer(), payload as SegmentSetConstraintRulesEngineEvent)
            SegmentEvents.REQUEST_SEGMENT_DATA_RESET_EVENT -> json.encodeToString(SegmentResetRequestEvent.serializer(), payload as SegmentResetRequestEvent)
        }
    }

    override fun decode(streamType: String, eventType: String, payload: String): Any {
        return when (eventType) {
            SegmentEvents.CREATE_SEGMENT_EVENT.name -> json.decodeFromString(SegmentCreatedEvent.serializer(), payload)
            SegmentEvents.GROUPING_KEY_ADDED_EVENT.name -> json.decodeFromString(SegmentGroupingKeyAddedEvent.serializer(), payload)
            SegmentEvents.ADD_CONSTRAINT_EVENT.name -> json.decodeFromString(SegmentAddEntryConstraintEvent.serializer(), payload)
            SegmentEvents.SET_CONSTRAINT_RULES_ENGINE_EVENT.name -> json.decodeFromString(SegmentSetConstraintRulesEngineEvent.serializer(), payload)
            SegmentEvents.REQUEST_SEGMENT_DATA_RESET_EVENT.name -> json.decodeFromString(SegmentResetRequestEvent.serializer(), payload)
            else -> throw IllegalArgumentException()
        }
    }

}
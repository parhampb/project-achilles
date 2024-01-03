package com.siliconatom.achilles.fallowgroups.serialiser

import com.siliconatom.achilles.eventstore.api.SerialiserPayload
import com.siliconatom.achilles.fallowgroups.domain.*
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

class FallowGroupsPayloadSerialiser: SerialiserPayload {

    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    override fun encode(streamType: String, eventType: String, payload: Any): String {
        return when (FallowGroupEvents.valueOf(eventType)) {
            FallowGroupEvents.FALLOW_GROUP_INITIALISED_EVENT -> json.encodeToString(FallowGroupInitialisedEvent.serializer(), payload as FallowGroupInitialisedEvent)
            FallowGroupEvents.SEGMENT_LINKED_EVENT -> json.encodeToString(SegmentLinkedEvent.serializer(), payload as SegmentLinkedEvent)
            FallowGroupEvents.RANDOMISED_INCLUSION_SET_EVENT -> json.encodeToString(RandomisedInclusionSetEvent.serializer(), payload as RandomisedInclusionSetEvent)
            FallowGroupEvents.ROLLING_EXIT_SET_EVENT -> TODO("not done yet")
            FallowGroupEvents.SEGMENT_GROUPING_KEY_ENTERED_FALLOW_GROUP_EVENT -> json.encodeToString(SegmentGroupingKeyEnteredFallowGroupEvent.serializer(), payload as SegmentGroupingKeyEnteredFallowGroupEvent)
            FallowGroupEvents.SEGMENT_GROUPING_KEY_EXCLUDED_FROM_FALLOW_GROUP_EVENT -> json.encodeToString(SegmentGroupingKeyExcludedFromFallowGroupEvent.serializer(), payload as SegmentGroupingKeyExcludedFromFallowGroupEvent)
        }
    }

    override fun decode(streamType: String, eventType: String, payload: String): Any {
        return when (eventType) {
            FallowGroupEvents.FALLOW_GROUP_INITIALISED_EVENT.name -> json.decodeFromString(FallowGroupInitialisedEvent.serializer(), payload)
            FallowGroupEvents.SEGMENT_LINKED_EVENT.name -> json.decodeFromString(SegmentLinkedEvent.serializer(), payload)
            FallowGroupEvents.RANDOMISED_INCLUSION_SET_EVENT.name -> json.decodeFromString(RandomisedInclusionSetEvent.serializer(), payload)
            FallowGroupEvents.ROLLING_EXIT_SET_EVENT.name -> TODO("not done yet")
            FallowGroupEvents.SEGMENT_GROUPING_KEY_ENTERED_FALLOW_GROUP_EVENT.name -> json.decodeFromString(SegmentGroupingKeyEnteredFallowGroupEvent.serializer(), payload)
            FallowGroupEvents.SEGMENT_GROUPING_KEY_EXCLUDED_FROM_FALLOW_GROUP_EVENT.name -> json.decodeFromString(SegmentGroupingKeyExcludedFromFallowGroupEvent.serializer(), payload)
            else -> throw IllegalArgumentException()
        }
    }

}
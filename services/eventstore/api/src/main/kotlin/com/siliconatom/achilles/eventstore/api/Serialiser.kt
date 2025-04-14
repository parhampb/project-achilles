package com.siliconatom.achilles.eventstore.api

interface SerialiserPayload {
    fun decode(streamType: String, eventType: String, payload: String): Any
    fun encode(streamType: String, eventType: String, payload: Any): String
}

interface SerialiserMetadata {
    fun decodeMap(streamType: String, payload: String): Map<String, Any>
    fun encodeMap(streamType: String, payload: Map<String, Any>): String
}

interface FullSerialiser: SerialiserPayload, SerialiserMetadata

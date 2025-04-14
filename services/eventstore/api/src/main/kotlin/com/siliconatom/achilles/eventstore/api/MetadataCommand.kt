package com.siliconatom.achilles.eventstore.api

interface MetadataCommand {
    val metadata: MutableMap<String, Any>
}
package com.siliconatom.achilles.eventstore.api

open class AggregateRoot(
    val id: String,
) {
    init {
        require(id.isNotBlank()) { "aggregate root id must be a non blank string" }
    }

    private val handlers: MutableMap<String, (event: Any) -> Unit> = mutableMapOf()

    private val unpublishedEvents = mutableListOf<EventEnvelope>()
    var versionNumber = 0u
        private set
    var committedVersionNumber = 0u
        private set

    fun getUnpublishedEvents() = unpublishedEvents.toList()

    fun load(envelopes: Iterable<EventEnvelope>) {
        envelopes.forEach {
            handle(it)
            versionNumber = it.getVersion()
        }
        committedVersionNumber = versionNumber
    }

    fun load(metadata: StreamMetadata) {
        committedVersionNumber = metadata.version
        versionNumber = metadata.version
    }

    fun commit() {
        unpublishedEvents.clear()
        committedVersionNumber = versionNumber
    }

    protected fun add(event: GenericEventEnvelope) {
        apply(event)
        unpublishedEvents.add(event)
    }

    protected fun add(eventType: String, payload: Any) {
        val envelope = GenericEventEnvelope(eventType, ++versionNumber, payload)
        add(envelope)
    }

    protected fun add(eventType: String, payload: Any, metadata: MutableMap<String, Any>) {
        val envelope = GenericEventEnvelope(eventType, ++versionNumber, payload, metadata)
        add(envelope)
    }

    protected fun <T> registerHandler(eventType: String, consumer: (event: T) -> Unit) {
        @Suppress("UNCHECKED_CAST")
        handlers[eventType] = consumer as (Any) -> Unit
    }

    private fun apply(event: GenericEventEnvelope) {
        handle(event)
    }

    private fun handle(event: EventEnvelope) {
        if (!handlers.containsKey(event.getType())) throw RuntimeException("aggregate cannot handle event[${event.getType()}]")
        handlers[event.getType()]!!(event.getPayload())
    }

}

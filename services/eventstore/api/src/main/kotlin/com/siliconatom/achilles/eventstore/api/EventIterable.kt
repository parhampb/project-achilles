package com.siliconatom.achilles.eventstore.api

class EventIterable<T>(
    private val pageReader: (bookmark: T, limit: Int) -> List<StreamEnclosedEnvelope<T>>,
    private val startingBookmark: T,
    private val readLimit: Int,
    private val delayFunction: DelayFunction,
): Iterable<StreamEnclosedEnvelope<T>> {
    override fun iterator(): Iterator<StreamEnclosedEnvelope<T>> {
        return EventIterator(
            pageReader,
            startingBookmark,
            readLimit,
            delayFunction,
        )
    }
}

private class EventIterator<T>(
    private val pageReader: (bookmark: T, limit: Int) -> List<StreamEnclosedEnvelope<T>>,
    startingBookmark: T,
    private val readLimit: Int,
    private val delayFunction: DelayFunction,
): Iterator<StreamEnclosedEnvelope<T>> {

    private var lastReadBookmark = startingBookmark
    private var pageEvents = listOf<StreamEnclosedEnvelope<T>>()
    private var pageEventsIndex = 0

    override fun hasNext(): Boolean = true

    override fun next(): StreamEnclosedEnvelope<T> {
        if (pageEventsIndex == pageEvents.size) {
            loadNextPage()
            pageEventsIndex = 0
        }
        return pageEvents[pageEventsIndex++]
    }

    private fun loadNextPage() {
        var retryCount = 0;
        do {
            pageEvents = pageReader(lastReadBookmark, readLimit)
            if (pageEvents.isNotEmpty()) {
                val lastIndex = pageEvents.size - 1
                lastReadBookmark = pageEvents[lastIndex].bookmarkedEventEnvelope.getBookmark().get()
                retryCount = 0
            } else {
                retryCount++
            }
            wait(retryCount)
        } while (retryCount > 0)
    }

    private fun wait(retryCount: Int) {
        val sleepDuration = delayFunction(retryCount)
        if (!sleepDuration.isZero) {
            Thread.sleep(sleepDuration.toMillis())
        }
    }

}
package com.siliconatom.achilles.eventstore.api

class EventIterable(
    private val pageReader: (bookmark: Bookmark, limit: Int) -> List<StreamEnclosedEnvelope>,
    private val startingBookmark: Bookmark,
    private val readLimit: Int,
    private val delayFunction: DelayFunction,
): Iterable<StreamEnclosedEnvelope> {
    override fun iterator(): Iterator<StreamEnclosedEnvelope> {
        return EventIterator(
            pageReader,
            startingBookmark,
            readLimit,
            delayFunction,
        )
    }
}

private class EventIterator(
    private val pageReader: (bookmark: Bookmark, limit: Int) -> List<StreamEnclosedEnvelope>,
    startingBookmark: Bookmark,
    private val readLimit: Int,
    private val delayFunction: DelayFunction,
): Iterator<StreamEnclosedEnvelope> {

    private var lastReadBookmark = startingBookmark
    private var pageEvents = listOf<StreamEnclosedEnvelope>()
    private var pageEventsIndex = 0

    override fun hasNext(): Boolean = true

    override fun next(): StreamEnclosedEnvelope {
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
                lastReadBookmark = pageEvents[lastIndex].bookmarkedEventEnvelope.getBookmark()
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
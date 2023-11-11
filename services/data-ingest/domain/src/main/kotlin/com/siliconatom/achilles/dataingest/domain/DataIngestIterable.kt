package com.siliconatom.achilles.dataingest.domain

class DataIngestIterable<T>(
    private val pageReader: (bookmark: T, limit: Int) -> List<EnclosedContractEvent<T>>,
    private val fromBookmark: T,
    private val readLimit: Int,
): Iterable<EnclosedContractEvent<T>> {
    override fun iterator(): Iterator<EnclosedContractEvent<T>> {
        return DataIngestIterator(
            pageReader,
            fromBookmark,
            readLimit
        )
    }
}

private class DataIngestIterator<T>(
    private val pageReader: (bookmark: T, limit: Int) -> List<EnclosedContractEvent<T>>,
    fromBookmark: T,
    private val readLimit: Int,
): Iterator<EnclosedContractEvent<T>> {

    private var lastReadBookmark = fromBookmark
    private var pageEvents = listOf<EnclosedContractEvent<T>>()
    private var pageEventsIndex = 0

    override fun hasNext(): Boolean = true

    override fun next(): EnclosedContractEvent<T> {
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
                lastReadBookmark = pageEvents[lastIndex].bookmark.get()
                retryCount = 0
            } else {
                retryCount++
            }
            wait(retryCount)
        } while (retryCount > 0)
    }

    private fun wait(retryCount: Int) {
        if (retryCount > 0) {
            val sleepDuration = 500L
            Thread.sleep(sleepDuration)
        }
    }

}

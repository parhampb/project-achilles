package com.siliconatom.achilles.dataingest.domain

data class InMemoryDataIngestBookmark(
    val position: Int,
): DataIngestionBookmark<Int> {
    override fun get(): Int = position
}
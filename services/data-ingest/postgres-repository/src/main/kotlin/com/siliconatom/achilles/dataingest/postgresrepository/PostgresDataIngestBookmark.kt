package com.siliconatom.achilles.dataingest.postgresrepository

import com.siliconatom.achilles.dataingest.domain.DataIngestionBookmark

data class PostgresDataIngestBookmark(
    val txId: Long,
    val eventPosition: Int,
): DataIngestionBookmark<PostgresDataIngestBookmark> {

    companion object {
        fun createEmpty() = PostgresDataIngestBookmark(txId = 0L, eventPosition = 0)
    }

    override fun get(): PostgresDataIngestBookmark = this

}

package com.siliconatom.achilles.dataingest.postgresrepository

import com.siliconatom.achilles.dataingest.domain.DataIngestionBookmark

data class PostgresDataIngestionBookmark(
    val txId: Long,
    val eventPosition: Int,
): DataIngestionBookmark<PostgresDataIngestionBookmark> {

    companion object {
        fun createEmpty() = PostgresDataIngestionBookmark(txId = 0L, eventPosition = 0)
    }

    override fun get(): PostgresDataIngestionBookmark = this

}

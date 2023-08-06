package com.siliconatom.achilles.eventstore.postgres

import com.siliconatom.achilles.eventstore.api.Bookmark

data class PostgresBookmark(
    val txId: Long,
    val version: Int,
): Bookmark<PostgresBookmark> {
    override fun get(): PostgresBookmark = this
}

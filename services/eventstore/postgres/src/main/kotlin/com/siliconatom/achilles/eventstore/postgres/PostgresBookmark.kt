package com.siliconatom.achilles.eventstore.postgres

import com.siliconatom.achilles.eventstore.api.Bookmark

internal const val POSTGRES_BOOKMARK_TX_ID = "txId"
internal const val POSTGRES_BOOKMARK_VERSION = "version"

data class PostgresBookmark(
    val txId: Long,
    val version: Int,
): Bookmark() {
    override fun get(): Map<String, Any> = mapOf(
        POSTGRES_BOOKMARK_TX_ID to txId,
        POSTGRES_BOOKMARK_VERSION to version,
    )
}

package com.siliconatom.achilles.segmentprocessor.app

object Environment {
    val databaseConnectionDataIngest = PostgresConnection(
        host = getStringEnv("DB_DATA_INGEST_HOST"),
        name = getStringEnv("DB_DATA_INGEST_NAME"),
        port = getIntEnv("DB_DATA_INGEST_PORT"),
        user = getStringEnv("DB_DATA_INGEST_USER"),
        password = getStringEnv("DB_DATA_INGEST_PASSWORD"),
        sslMode = getOptionalStringEnv("DB_DATA_INGEST_SSL_MODE"),
    )

    val databaseConnectionEventStore = PostgresConnection(
        host = getStringEnv("DB_EVENT_STORE_HOST"),
        name = getStringEnv("DB_EVENT_STORE_NAME"),
        port = getIntEnv("DB_EVENT_STORE_PORT"),
        user = getStringEnv("DB_EVENT_STORE_USER"),
        password = getStringEnv("DB_EVENT_STORE_PASSWORD"),
        sslMode = getOptionalStringEnv("DB_EVENT_STORE_SSL_MODE"),
    )

    val databaseConnectionSegmentProcessor = PostgresConnection(
        host = getStringEnv("DB_SEGMENT_PROCESSOR_HOST"),
        name = getStringEnv("DB_SEGMENT_PROCESSOR_NAME"),
        port = getIntEnv("DB_SEGMENT_PROCESSOR_PORT"),
        user = getStringEnv("DB_SEGMENT_PROCESSOR_USER"),
        password = getStringEnv("DB_SEGMENT_PROCESSOR_PASSWORD"),
        sslMode = getOptionalStringEnv("DB_SEGMENT_PROCESSOR_SSL_MODE"),
    )
}

private fun getStringEnv(key: String): String {
    val value = System.getenv(key)
    if (value.isNullOrBlank()) throw RuntimeException("$key must be a non blank value")
    return value
}

private fun getOptionalStringEnv(key: String): String? {
    val value = System.getenv(key) ?: return null
    if (value.isBlank()) throw RuntimeException("$key must be a non blank value")
    return value
}

private fun getIntEnv(key: String): Int {
    val value = getStringEnv(key)
    return value.toIntOrNull() ?: throw RuntimeException("$key must be a numeric integer")
}

data class PostgresConnection(
    val host: String,
    val name: String,
    val port: Int,
    val user: String,
    val password: String,
    val sslMode: String?,
)

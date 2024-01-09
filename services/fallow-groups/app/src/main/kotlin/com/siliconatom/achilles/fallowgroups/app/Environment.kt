package com.siliconatom.achilles.fallowgroups.app

object Environment {
    val servicePort = getIntEnv("SERVICE_PORT")

    val eventStoreDatabaseConnection = PostgresConnection(
        getStringEnv("DB_EVENT_STORE_HOST"),
        getStringEnv("DB_EVENT_STORE_NAME"),
        getIntEnv("DB_EVENT_STORE_PORT"),
        getStringEnv("DB_EVENT_STORE_USER"),
        getStringEnv("DB_EVENT_STORE_PASSWORD"),
        getOptionalStringEnv("DB_EVENT_STORE_SSL_MODE"),
    )

    val sinkProcessorSegmentFallowGroupsApiKey = getStringEnv("SINK_PROCESSOR_SEGMENT_FALLOW_GROUPS_API_KEY")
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

package com.siliconatom.achilles.sinkprocessor.segmentfallowgroupspm

object Environment {
    val segmentProcessorDatabaseConnection = PostgresConnection(
        getStringEnv("DB_SEGMENT_PROCESSOR_HOST"),
        getStringEnv("DB_SEGMENT_PROCESSOR_NAME"),
        getIntEnv("DB_SEGMENT_PROCESSOR_PORT"),
        getStringEnv("DB_SEGMENT_PROCESSOR_USER"),
        getStringEnv("DB_SEGMENT_PROCESSOR_PASSWORD"),
        getOptionalStringEnv("DB_SEGMENT_PROCESSOR_SSL_MODE"),
    )

    val fallowGroupsServiceUrl = getStringEnv("FALLOW_GROUPS_SERVICE_URL")
    val fallowGroupsApiKey = getStringEnv("FALLOW_GROUPS_API_KEY")
    val fallowGroupId = getStringEnv("FALLOW_GROUP_ID")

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
package com.siliconatom.achilles.computedcontractfieldprocessor.appoutput

object Environment {
    val databaseConnectionContracts = PostgresConnection(
        host = getStringEnv("DB_CONTRACTS_HOST"),
        name = getStringEnv("DB_CONTRACTS_NAME"),
        port = getIntEnv("DB_CONTRACTS_PORT"),
        user = getStringEnv("DB_CONTRACTS_USER"),
        password = getStringEnv("DB_CONTRACTS_PASSWORD"),
        sslMode = getOptionalStringEnv("DB_CONTRACTS_SSL_MODE"),
    )

    val dataIngestServiceUrl = getStringEnv("DATA_INGEST_SERVICE_URL")
    val dataIngestApiKey = getStringEnv("DATA_INGEST_API_KEY")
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
